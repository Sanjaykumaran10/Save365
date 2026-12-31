# Release bundle verification (QA only)

The Store Bundle Verification workflow validates the exact unsigned bundle from a successful Android CI run, not a rebuilt approximation. It confirms the source commit and SHA-256, downloads the official bundletool 1.18.3 JAR and verifies the pinned digest, checks the merged bundle manifest and requested 16 KB packaging alignment, builds a universal APK with a temporary runner-local key, and checks its signing and ZIP alignment. Only verification reports are uploaded.

The initial branch run targets Android CI run 53039714705, commit 512dc1944aa5e04f8bde7ae30b4cb1ed1582b938, version 1.1.0 (16), AAB SHA-256 eb675c418ac040e8b87b5bc4a04daf6d260a597a839ff367c4527ac3be85e8e2. For later candidates, dispatch the workflow with the actual successful run ID, commit and bundle SHA-256 plus expected version. The QA-generated APK cannot update an installation signed with the permanent release key and is not distributed.

These checks are not real-device tests, native runtime tests on a 16 KB device, Play App Signing enrollment, or store approval. The owner must still test the original signed APK and separately confirm the enrolled upload key and Play-generated signing certificate.

References:
- https://developer.android.com/tools/bundletool
- https://developer.android.com/guide/practices/page-sizes
- https://github.com/google/bundletool/releases/tag/1.18.3
- https://github.com/ScoopInstaller/Main/blob/master/bucket/bundletool.json (independent pinned artifact digest)
