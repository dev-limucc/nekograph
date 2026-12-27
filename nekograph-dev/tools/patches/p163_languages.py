"""Our texts in other languages (values-ru, values-uz) go into the text tables of those languages, as Telegram's own do."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
P = 'buildSrc/src/main/kotlin/org/telegram/plugin/'

x.sub(P + 'TelegramBuildPlugin.kt', '''                    project.fileTree("src/main/res") {
                        include("values-*/strings.xml")
                    }
''', '''                    project.fileTree("src/main/res") {
                        include("values-*/strings.xml")
                    },
                    project.fileTree("src/neko/res") { include("values-*/strings_neko.xml") } // NEKO:B10
''')
x.sub(P + 'TelegramBuildAppPlugin.kt', '''                    project.fileTree("src/main/res") {
                        include("values-*/strings.xml")
                    }
''', '''                    project.fileTree("src/main/res") {
                        include("values-*/strings.xml")
                    },
                    telegramModule.fileTree("src/neko/res") { include("values-*/strings_neko.xml") } // NEKO:B11
''')
x.finish()
