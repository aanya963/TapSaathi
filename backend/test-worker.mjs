// Explicit live smoke test: only the generated fixture is uploaded. Never run in CI.
import {readFileSync} from 'node:fs';
const values={};
for(const line of readFileSync(new URL('./.dev.vars',import.meta.url),'utf8').split('\n')){if(!line||!line.includes('='))continue;const i=line.indexOf('=');const value=line.slice(i+1);values[line.slice(0,i)]=value.startsWith('"')?JSON.parse(value):value;}
if(values.FREE_TIER_CONFIRMED!=='true')throw Error('Confirm free-tier eligibility and billing off first.');
const {endpoint}=JSON.parse(readFileSync(new URL('./.connection.json',import.meta.url),'utf8'));
const payload={task:'Make text larger on this dummy settings screen',current_instruction:'Find the text-size option',language:'en',safe_test_context:true,width:600,height:400,screenshot:readFileSync(new URL('./test/fixtures/demo-settings.jpg',import.meta.url)).toString('base64')};
const response=await fetch(endpoint+'/api/guide',{method:'POST',headers:{Authorization:'Bearer '+values.PRIVATE_ACCESS_TOKEN,'Content-Type':'application/json','User-Agent':'TapSaath-Test/1.0'},body:JSON.stringify(payload),signal:AbortSignal.timeout(45000)});
const result=await response.json();
console.log('Private Worker vision test:',response.status,result.next_instruction??result.error);
if(!response.ok)process.exitCode=1;
