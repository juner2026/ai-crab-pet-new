from pathlib import Path
import hashlib
import re

root = Path(__file__).resolve().parents[1]
source = root / 'app/src/main/java/com/juner2026/crabpet/PetService.java'
raw = source.read_bytes()
blob = hashlib.sha1(b'blob ' + str(len(raw)).encode() + bytes([0]) + raw).hexdigest()
if blob != 'f914a023a9cd6f913300f13607269fb95396c3e8':
    raise SystemExit('PetService changed; review integration anchors before building')
text = raw.decode('utf-8')

def replace_once(old, new):
    global text
    if text.count(old) != 1:
        raise SystemExit('Missing or ambiguous anchor: ' + old[:65])
    text = text.replace(old, new, 1)

replace_once('public class PetService extends Service {', '''public class PetService extends Service {
 private DualPetBridge dualBridge;
 private void startDualBridge(){
  if(crabView==null)return;
  if(dualBridge==null){dualBridge=new DualPetBridge(this,crabView,this::say);}
  else{dualBridge.bind(crabView);}
  dualBridge.start();
 }
 private void stopDualBridge(){
  if(dualBridge!=null){dualBridge.destroy();dualBridge=null;}
 }
''')
replace_once('channel();startForeground(7,notification());show();', '''channel();startForeground(7,notification());
  if(!android.provider.Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY;}
  if(root!=null){startDualBridge();return START_STICKY;}
  show();
  startDualBridge();''')
replace_once('monitor.start();', '// Offline beta: do not start environment monitoring.')
replace_once('h.postDelayed(watcher,4000);', '// Offline beta: do not start screenshot watcher.')
replace_once('ws.setAllowUniversalAccessFromFileURLs(true);','ws.setAllowUniversalAccessFromFileURLs(false);ws.setBlockNetworkLoads(true);')
replace_once('ws.setAllowFileAccessFromFileURLs(true);','ws.setAllowFileAccessFromFileURLs(false);')
replace_once('ws.setAllowContentAccess(true);','ws.setAllowContentAccess(false);')

def hook(pattern, statement):
    global text
    matches = list(re.finditer(pattern, text))
    if len(matches) != 1:
        raise SystemExit('Expected one method for ' + pattern)
    pos = matches[0].end()
    text = text[:pos] + '\n  ' + statement + '\n' + text[pos:]

hook(r'private\s+boolean\s+handleTouch\s*\(\s*MotionEvent\s+e\s*\)\s*\{','if(dualBridge!=null)dualBridge.observeTouch(e);')
hook(r'public\s+void\s+onDestroy\s*\(\s*\)\s*\{','stopDualBridge();')
config = r'public\s+void\s+onConfigurationChanged\s*\([^)]*\)\s*\{'
if re.search(config,text):
    hook(config,'if(dualBridge!=null)dualBridge.screenChanged();')
else:
    replace_once('private DualPetBridge dualBridge;', '''private DualPetBridge dualBridge;
 @Override public void onConfigurationChanged(android.content.res.Configuration config){
  super.onConfigurationChanged(config);
  if(dualBridge!=null)dualBridge.screenChanged();
 }''')

if not re.search(r'void\s+say\s*\(\s*String\s+\w+\s*\)',text):
    raise SystemExit('Original speech method could not be verified')
for method in ('sbPoll','sbPush'):
    pattern = r'\bvoid\s+' + method + r'\s*\([^)]*\)\s*\{'
    if re.search(pattern,text):
        hook(pattern,'if(offlineDualMode())return;')
    elif re.search(r'\b'+method+r'\s*\(',text):
        raise SystemExit('Review legacy cloud method: '+method)
replace_once('private DualPetBridge dualBridge;', 'private DualPetBridge dualBridge;\n private boolean offlineDualMode(){return true;}')
source.write_text(text,encoding='utf-8')
print('Dual pet lifecycle integrated in disposable build checkout.')
