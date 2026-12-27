"""Makes the private signing key of the phone app once. Its password is written only beside the key, never shown."""
import pathlib, secrets, subprocess, sys
d = pathlib.Path('C:/dev/tg-next/keys'); store = d / 'nekograph.keystore'; props = d / 'signing.properties'
if store.exists(): sys.exit('key is there already')
d.mkdir(exist_ok=True)
pw = secrets.token_urlsafe(30)
r = subprocess.run(['C:/Program Files/Microsoft/jdk-17.0.19.10-hotspot/bin/keytool.exe', '-genkeypair', '-keystore', str(store), '-storetype', 'PKCS12', '-alias', 'nekograph', '-keyalg', 'RSA', '-keysize', '4096',
                    '-validity', '18250', '-dname', 'CN=Nekograph', '-storepass:env', 'NEKO_PW', '-keypass:env', 'NEKO_PW'], env={**__import__('os').environ, 'NEKO_PW': pw}, capture_output=True, text=True)
if r.returncode: sys.exit('keytool failed: ' + (r.stderr or r.stdout)[-300:].replace(pw, '***'))
props.write_text('storeFile=C:/dev/tg-next/keys/nekograph.keystore\nstorePassword=%s\nkeyAlias=nekograph\nkeyPassword=%s\n' % (pw, pw))
print('made', store.stat().st_size, 'bytes')
