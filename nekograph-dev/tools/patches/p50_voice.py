"""The voice changer in both recorders, and its button while recording."""
import sys, pathlib; sys.path.insert(0, str(pathlib.Path(__file__).parent))
from patchlib import Patch
x = Patch(sys.argv[1])
O = 'TMessagesProj/src/main/java/org/telegram/'
E = O + 'ui/Components/ChatActivityEnterView.java'
M = O + 'messenger/MediaController.java'
A = O + 'utils/recorder/audio/AudioCapture.java'
x.sub(M, 'audioRecorder = new AudioRecord(MediaRecorder.AudioSource.DEFAULT, sampleRate,', 'audioRecorder = new AudioRecord(MediaRecorder.AudioSource.DEFAULT, org.nekograph.Hook.recordRate(sampleRate), /* NEKO:VC1 */', 2)
x.before(M, '                    VoiceLiveTap.feed(buffer, len, sampleRate,', '                    org.nekograph.Hook.voice(buffer, len, sampleRate); // NEKO:VC2\n')
x.sub(A, '                    MediaRecorder.AudioSource.DEFAULT,\n                    SAMPLE_RATE,', '                    MediaRecorder.AudioSource.DEFAULT,\n                    org.nekograph.Hook.recordRate(SAMPLE_RATE), // NEKO:VC3', 1)
x.before(A, '        if (encoder == null || encoder.writeFrame(frameBuffer, byteCount) == 0) {\n', '        org.nekograph.Hook.voice(frameBuffer, byteCount, SAMPLE_RATE); // NEKO:VC4\n')
x.before(E, '        public final RectF onceRect = new RectF();\n', '        private final org.nekograph.feature.voice.VoiceButton voiceButton = new org.nekograph.feature.voice.VoiceButton(this, parentFragment); // NEKO:VC5\n')
x.before(E, '            drawNewVoiceOverlay(canvas);\n        }\n', '            voiceButton.draw(canvas, rectF, controlsScale * (1f - exitTransition) * slideToCancelLockProgress * snapAnimationProgress, !isInVideoMode() && !dictHold(), r -> { if (useGlassDesign) drawFloatPill(canvas, r, dpf2(18), 0, 0, 0, 1f, floatGlass(3)); else canvas.drawRoundRect(r, dpf2(18), dpf2(18), lockBackgroundPaint); }); // NEKO:VC6\n')
x.sub(E, 'floatGlass = new BlurredBackgroundDrawable[3];', 'floatGlass = new BlurredBackgroundDrawable[4]; /* NEKO:VC7 */', 1)
x.before(E, '            if (event.getAction() == MotionEvent.ACTION_DOWN) {\n                if (sendButtonVisible) {\n                    // [DICTATION] the whole', '            if (voiceButton.touch(event)) return true; // NEKO:VC8\n')
W = 'TMessagesProj_Modules/webrtc/src/main/java/org/webrtc/audio/'
x.after(W + 'JavaAudioDeviceModule.java', 'public class JavaAudioDeviceModule implements AudioDeviceModule {\n', '  public interface Changer { void change(java.nio.ByteBuffer sound, int length, int rate); } // NEKO:VC9\n  public static volatile Changer changer;\n\n')
x.before(W + 'WebRtcAudioRecord.java', '          // It\'s possible we\'ve been shut down during the read,', '          final JavaAudioDeviceModule.Changer changer = JavaAudioDeviceModule.changer; // NEKO:VC10\n          if (changer != null && audioRecord.getChannelCount() == 1) { byteBuffer.position(0); changer.change(byteBuffer, bytesRead, audioRecord.getSampleRate()); }\n')
x.finish()
