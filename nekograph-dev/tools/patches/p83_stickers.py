"""The order of the favourite stickers can be set."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
M = 'TMessagesProj/src/main/java/org/telegram/messenger/MediaDataController.java'
a = '    public ArrayList<TLRPC.Document> getRecentStickers(int type) {'
x.sub(M, a, '    public void setFavorites(java.util.List<TLRPC.Document> stickers) { recentStickers[TYPE_FAVE] = new ArrayList<>(stickers); processLoadedRecentDocuments(TYPE_FAVE, recentStickers[TYPE_FAVE], false, 0, true); } // NEKO:FE1\n\n' + a, 1)
x.finish()
