"""The rest of what is general: a file that is half sent or half loaded goes on in parts that fit to what is there. Hooks RW1 to RW3."""
import sys
from patchlib import Patch

x = Patch(sys.argv[1])
P = 'TMessagesProj/src/main/java/org/telegram/messenger/'
x.sub(P + 'FileUploadOperation.java', 'fileKey = Utilities.MD5(uploadingFilePath + (isEncrypted ? "enc" : ""));',
      'fileKey = Utilities.MD5(uploadingFilePath + (isEncrypted ? "enc" : "") + uploadChunkSize); // NEKO:RW1')
x.after(P + 'FileLoadOperation.java', """                    downloadedBytes -= (range.end - range.start);
                }
                requestedBytesCount = downloadedBytes;
""", """                for (Range hole : notLoadedBytesRanges) currentDownloadChunkSize = org.nekograph.Hook.fittingPart(currentDownloadChunkSize, hole.start, hole.end < totalBytesCount ? hole.end : 0); // NEKO:RW2
                if (canUseDownloadByteBudget()) updateDownloadByteBudget(); // NEKO:RW2
""")
x.sub(P + 'FileLoadOperation.java', """                PreloadRange range = preloadedBytesRanges.get(requestInfo.offset);
                if (range != null) {
""", """                PreloadRange range = preloadedBytesRanges.get(requestInfo.offset);
                if (range != null && (range.length == currentDownloadChunkSize || requestInfo.offset + range.length >= totalBytesCount)) { // NEKO:RW3
""")
x.finish()
