# LIMIT 200
# Messages: instant delete, bookmarks and favourites of a group that grew, "Edit" beside an album, messages with numbers of their own, the open Timeline, a font from a file, music that stops, links to videos, the small window. Made up on the phone, nothing is sent.
bash "$(dirname "$0")/message2_test.sh" instant marks albums planned news fontfile music links window && echo "MESSAGE4 DONE"
