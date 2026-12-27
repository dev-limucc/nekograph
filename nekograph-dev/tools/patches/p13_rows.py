"""Rows of our settings pages may have a description of more than one line."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
x.sub('TMessagesProj/src/main/java/org/telegram/ui/Components/UniversalAdapter.java', '                final boolean multiline = item.subtext != null && item.subtext.toString().contains("\\n");\n                checkCell1.', '                final boolean multiline = item.subtext != null && (item.object == org.nekograph.Hook.WRAP || item.subtext.toString().contains("\\n")); // NEKO:U1\n                checkCell1.')
x.finish()
