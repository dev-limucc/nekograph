"""IPv6 first, if the user wants it."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
x.sub('TMessagesProj/src/main/java/org/telegram/tgnet/ConnectionsManager.java', '                if (forceTryIpV6) {', '                if (forceTryIpV6 || org.nekograph.feature.proxy.ServersPage.ipv6.on()) { // NEKO:NW2')
x.finish()
