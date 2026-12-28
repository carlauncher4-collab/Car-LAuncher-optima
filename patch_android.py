import glob, os, re

MAIN = '''package __PKG__;

import android.os.Bundle;
import android.view.WindowManager;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(AppLauncherPlugin.class);
        registerPlugin(MediaPlugin.class);
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_FULLSCREEN);
    }
}
'''
HOME = '''
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.HOME" />
                <category android:name="android.intent.category.DEFAULT" />
            </intent-filter>
'''
man = 'android/app/src/main/AndroidManifest.xml'
s = open(man, encoding='utf-8').read()
if 'android.intent.category.HOME' not in s:
    i = s.index('</intent-filter>') + len('</intent-filter>')
    s = s[:i] + '\n' + HOME + s[i:]
if 'ACCESS_FINE_LOCATION' not in s:
    perms = ''.join('    <uses-permission android:name="android.permission.%s" />\n' % p
                    for p in ['ACCESS_FINE_LOCATION', 'ACCESS_COARSE_LOCATION', 'QUERY_ALL_PACKAGES', 'WAKE_LOCK'])
    s = s.replace('</manifest>', perms + '</manifest>')
SERVICE = '''
        <service android:name=".MediaListener" android:exported="true"
            android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE">
            <intent-filter>
                <action android:name="android.service.notification.NotificationListenerService" />
            </intent-filter>
        </service>
'''
if '.MediaListener' not in s:
    s = s.replace('</application>', SERVICE + '    </application>')
if 'ACCESS_NETWORK_STATE' not in s:
    s = s.replace('</manifest>', '    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />\n</manifest>')
open(man, 'w', encoding='utf-8').write(s)

main = glob.glob('android/app/src/main/java/**/MainActivity.java', recursive=True)[0]
pkg = re.search(r'package\s+([\w.]+);', open(main, encoding='utf-8').read()).group(1)
d = os.path.dirname(main)
open(os.path.join(d, 'AppLauncherPlugin.java'), 'w', encoding='utf-8').write(open('AppLauncherPlugin.java', encoding='utf-8').read().replace('__PKG__', pkg))
for n in ('MediaPlugin.java', 'MediaListener.java'):
    open(os.path.join(d, n), 'w', encoding='utf-8').write(open(n, encoding='utf-8').read().replace('__PKG__', pkg))
open(main, 'w', encoding='utf-8').write(MAIN.replace('__PKG__', pkg))
print('patched for package', pkg)
