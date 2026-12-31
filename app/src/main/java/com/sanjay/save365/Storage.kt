package com.sanjay.save365

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.room.*
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import java.time.LocalDate
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@Entity(tableName = "vault")
data class VaultRow(@PrimaryKey val id: Int = 1, val payload: ByteArray)
@Dao
interface VaultDao {
    @Query("SELECT * FROM vault WHERE id = 1") suspend fun load(): VaultRow?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(row: VaultRow)
}
@Database(entities = [VaultRow::class], version = 1, exportSchema = false)
abstract class VaultDatabase : RoomDatabase() {
    abstract fun vault(): VaultDao
}
object DeviceKeys {
    @Synchronized fun key(alias: String, algorithm: String, purpose: Int): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(algorithm, "AndroidKeyStore").run {
            val builder = KeyGenParameterSpec.Builder(alias, purpose).setKeySize(256)
            if (algorithm == KeyProperties.KEY_ALGORITHM_AES) {
                builder.setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            }
            if (algorithm == KeyProperties.KEY_ALGORITHM_HMAC_SHA256) builder.setDigests(KeyProperties.DIGEST_SHA256)
            init(builder.build()); generateKey()
        }
    }
}
class VaultStore(context: Context) {
    private val dao = Room.databaseBuilder(context, VaultDatabase::class.java, "savings-vault.db").build().vault()
    private fun cipherKey() = DeviceKeys.key("save365-data-v1", KeyProperties.KEY_ALGORITHM_AES,
        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
    private fun seal(bytes: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, cipherKey())
        return cipher.iv + cipher.doFinal(bytes)
    }
    private fun open(bytes: ByteArray): ByteArray {
        require(bytes.size >= 28)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, cipherKey(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        return cipher.doFinal(bytes.copyOfRange(12, bytes.size))
    }
    suspend fun load(): SavingsState = dao.load()?.let { StateJson.decode(String(open(it.payload), Charsets.UTF_8)) }
        ?: SavingsState()
    suspend fun save(state: SavingsState) {
        dao.save(VaultRow(payload = seal(StateJson.encode(state).toByteArray(Charsets.UTF_8))))
    }
}
object StateJson {
    fun encode(state: SavingsState): String = JSONObject().apply {
        put("selected", state.selected ?: JSONObject.NULL)
        put("mode", state.mode.name)
        put("weeklySelected", state.weeklySelected ?: JSONObject.NULL)
        put("challenges", JSONArray().apply { state.challenges.forEach { c ->
            put(JSONObject().apply {
                put("id", c.id); put("name", c.name); put("count", c.count); put("multiplier", c.multiplier)
                // An older app rejects GOAL rather than silently miscalculating its deposits.
                put("mode", if(c.goalAmount != null) "GOAL" else c.mode.name)
                if(c.goalAmount != null) {
                    put("goalAmount", c.goalAmount)
                    put("goalDeadline", c.goalDeadline.toString())
                }
                put("current", c.current ?: JSONObject.NULL); put("rollDay", c.rollDay); put("rerolls", c.rerolls)
                put("celebratedMilestones", JSONArray(c.celebratedMilestones.map { it.name }))
                put("closedAt", c.closedAt ?: JSONObject.NULL)
                put("withdrawnAtClose", c.withdrawnAtClose)
                put("closedReason", c.closedReason ?: JSONObject.NULL)
                put("deposits", JSONArray().apply { c.deposits.forEach { d ->
                    put(JSONObject().put("number", d.number).put("timestamp", d.timestamp))
                } })
            })
        } })
    }.toString()
    fun decode(raw: String): SavingsState {
        val root = JSONObject(raw)
        val arr = root.getJSONArray("challenges")
        require(arr.length() <= 500) { "Too many challenges." }
        val state = SavingsState(List(arr.length()) { i ->
            val c = arr.getJSONObject(i)
            val deposits = c.getJSONArray("deposits")
            require(deposits.length() <= 3650)
            val awards = c.optJSONArray("celebratedMilestones")?.let { list ->
                require(list.length() <= Milestone.entries.size)
                (0 until list.length()).map { Milestone.valueOf(list.getString(it)) }.toSet()
            } ?: emptySet()
            val storedMode = c.optString("mode", ChallengeMode.DAILY.name)
            val isGoal = storedMode == "GOAL"
            require(c.has("goalAmount") == isGoal && c.has("goalDeadline") == isGoal)
            Challenge(c.getString("id"), c.getString("name"), c.getInt("count"), c.getInt("multiplier"),
                List(deposits.length()) { j -> deposits.getJSONObject(j).let { Deposit(it.getInt("number"), it.getLong("timestamp")) } },
                if (c.isNull("current")) null else c.getInt("current"), c.getString("rollDay"), c.getInt("rerolls"), awards,
                if (c.isNull("closedAt")) null else c.getLong("closedAt"),
                if (c.has("withdrawnAtClose")) c.getLong("withdrawnAtClose") else 0L,
                if (c.isNull("closedReason")) null else c.getString("closedReason"),
                if(isGoal) ChallengeMode.DAILY else ChallengeMode.valueOf(storedMode),
                if(isGoal) c.getLong("goalAmount") else null,
                if(isGoal) LocalDate.parse(c.getString("goalDeadline")) else null)
        }, if (root.isNull("selected")) null else root.getString("selected"),
            ChallengeMode.valueOf(root.optString("mode", ChallengeMode.DAILY.name)),
            if (root.isNull("weeklySelected")) null else root.getString("weeklySelected"))
        require(state.challenges.map { it.id }.toSet().size == state.challenges.size)
        require(state.challenges.all { it.id.isNotBlank() && it.id.length <= 100 &&
            it.deposits.all { d -> d.timestamp >= 0 } &&
            (it.rollDay.isEmpty() || runCatching { java.time.LocalDate.parse(it.rollDay) }.isSuccess) })
        require(state.selected == null || state.challenges.any { it.id == state.selected && it.mode == ChallengeMode.DAILY })
        require(state.weeklySelected == null || state.challenges.any { it.id == state.weeklySelected && it.mode == ChallengeMode.WEEKLY })
        return state
    }
    fun csv(state:SavingsState):String = buildString {
        append("challenge,number,multiplier,amount_rupees,saved_at_utc,goal_amount_rupees,goal_deadline\r\n")
        fun field(value:String):String {
            val safe=if(value.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) "'"+value else value
            return "\""+safe.replace("\"","\"\"")+"\""
        }
        state.challenges.forEach { c -> c.deposits.forEach { d ->
            append(field(c.name));append(',');append(d.number);append(',');append(c.multiplier);append(',')
            append(c.amount(d.number));append(',');append(java.time.Instant.ofEpochMilli(d.timestamp));append(',')
            append(c.goalAmount ?: "");append(',');append(c.goalDeadline ?: "");append("\r\n")
        } }
    }
}


