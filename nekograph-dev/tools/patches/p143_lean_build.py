"""-PnekoLean: the phone build (minified) with the test commands, as the test app, for the emulator."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
f = 'TMessagesProj_AppStandalone/build.gradle'
x.sub(f, """            signingConfig signingConfigs.release
            minifyEnabled true
""", """            signingConfig project.hasProperty('nekoLean') ? signingConfigs.debug : signingConfigs.release // NEKO:B9
            if (project.hasProperty('nekoLean')) applicationIdSuffix ".beta"
            minifyEnabled true
""")
x.sub(f, """    flavorDimensions = ["minApi"]
""", """    if (project.hasProperty('nekoLean')) sourceSets { afatStandalone { setRoot 'src/afatDebug' } } // NEKO:B9b

    flavorDimensions = ["minApi"]
""")
x.finish()
