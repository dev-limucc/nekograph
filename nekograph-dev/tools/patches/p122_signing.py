"""The phone build is signed with the owner's private key (keys/, outside the repository) when it is there."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
G = 'TMessagesProj_AppStandalone/build.gradle'
x.sub(G, '''        release {
            storeFile file("../TMessagesProj/config/release.keystore")
            storePassword RELEASE_STORE_PASSWORD
            keyAlias RELEASE_KEY_ALIAS
            keyPassword RELEASE_KEY_PASSWORD
''', '''        release {
            def own = rootProject.file("../keys/signing.properties")
            def key = new Properties()
            if (own.exists()) own.withInputStream { key.load(it) }
            storeFile file(key.storeFile ?: "../TMessagesProj/config/release.keystore")
            storePassword key.storePassword ?: RELEASE_STORE_PASSWORD
            keyAlias key.keyAlias ?: RELEASE_KEY_ALIAS
            keyPassword key.keyPassword ?: RELEASE_KEY_PASSWORD
''')
x.finish()
