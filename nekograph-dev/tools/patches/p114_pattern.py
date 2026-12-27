"""Pattern as a third kind of code."""
import sys
from patchlib import Patch
x = Patch(sys.argv[1])
V = 'TMessagesProj/src/main/java/org/telegram/ui/Components/PasscodeView.java'
A = 'TMessagesProj/src/main/java/org/telegram/ui/PasscodeActivity.java'
L = 'org.nekograph.feature.lock.'
x.sub(V, '    protected int passcodeType() { return SharedConfig.passcodeType; } // NEKO:VG1\n',
      '    protected int codeType() { return SharedConfig.passcodeType; } // NEKO:VG1\n    protected final int passcodeType() { return ' + L + 'PatternPad.isPattern(codeType()) ? SharedConfig.PASSCODE_TYPE_PIN : codeType(); } // NEKO:VG66\n    protected ' + L + 'PatternLook patternLook() { return ' + L + 'PatternLook.APP; } // NEKO:VG66b\n    private ' + L + 'PatternPad pattern; // NEKO:VG66c\n')
x.sub(V, 'password = passwordEditText2.getString();', 'password = pattern != null ? pattern.code() : passwordEditText2.getString(); // NEKO:VG67')
x.sub(V, '    private void onPasscodeError() {\n', '    private void onPasscodeError() {\n        if (pattern != null) pattern.wrong(); // NEKO:VG67b\n')
x.sub(V, '        setVisibility(VISIBLE);\n        passwordEditText.setTransformationMethod(PasswordTransformationMethod.getInstance());\n        passwordEditText.setText("");',
      '        if (passcodeType() == SharedConfig.PASSCODE_TYPE_PIN) pattern = ' + L + 'PatternPad.overDigits(pattern, numbersFrameLayout, fingerprintView, passwordEditText2, codeType(), patternLook(), () -> processDone(false)); // NEKO:VG68\n        setVisibility(VISIBLE);\n        passwordEditText.setTransformationMethod(PasswordTransformationMethod.getInstance());\n        passwordEditText.setText("");')
x.sub(V, '                passcodeType() == SharedConfig.PASSCODE_TYPE_PASSWORD ? R.string.EnterPassword :\n', '                ' + L + 'PatternPad.isPattern(codeType()) ? R.string.NekoPatternDraw : // NEKO:VG69\n                passcodeType() == SharedConfig.PASSCODE_TYPE_PASSWORD ? R.string.EnterPassword :\n')
x.sub(A, 'LocaleController.getString(R.string.PasscodeSwitchToPassword));\n', 'LocaleController.getString(R.string.PasscodeSwitchToPassword));\n                        ' + L + 'PatternPad.offer(this, otherItem, switchItem, patternLook(), size -> { currentPasswordType = size; passwordEditText.setText(""); updateFields(); }); // NEKO:VG70\n')
x.sub(A, '    protected boolean hasCode() {', '    protected ' + L + 'PatternLook patternLook() { return ' + L + 'PatternLook.APP; } // NEKO:VG70b\n    private ' + L + 'PatternPad pattern; // NEKO:VG70c\n    protected boolean hasCode() {')
x.sub(A, '        boolean show = isPassword();\n', '        pattern = ' + L + 'PatternPad.overFields(pattern, codeFieldContainer, outlinePasswordView, type == TYPE_SETUP_CODE ? currentPasswordType : SharedConfig.passcodeType, patternLook(), () -> { passwordEditText.setText(pattern.code()); if (passcodeSetStep == 0) processNext(); else processDone(); }); // NEKO:VG71\n        if (pattern != null && type == TYPE_SETUP_CODE && passcodeSetStep == 0) descriptionTextSwitcher.setText(LocaleController.getString(R.string.NekoPatternNew), animate); // NEKO:VG71b\n        boolean show = isPassword();\n')
x.sub(A, '    private void onPasscodeError() {\n', '    private void onPasscodeError() {\n        if (pattern != null) pattern.wrong(); // NEKO:VG72\n')
x.finish()
