# LIMIT 200
# Messages: deleting with the file, the preview of what is typed, details, a font in a chat, holds in the panel with stickers, whole chats translated. Made up on the phone, nothing is sent.
bash "$(dirname "$0")/message2_test.sh" delete preview details font holds chats && echo "MESSAGE3 DONE"
