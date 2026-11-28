import {readFileSync} from 'node:fs';
import {handle} from './dist/index.js';
const values={};
for(const line of readFileSync(new URL('./.dev.vars',import.meta.url),'utf8').split('\n')){if(!line||!line.includes('='))continue;const i=line.indexOf('=');const v=line.slice(i+1);values[line.slice(0,i)]=v.startsWith('"')?JSON.parse(v):v;}
if(process.env.TEST_MODEL)values.GEMINI_MODEL=process.env.TEST_MODEL;
const env={...values,GUIDE_LIMITER:{limit:async()=>({success:true})}};
const payload={task:'Make text larger on this dummy settings screen',current_instruction:'Find the text size option',language:'en',safe_test_context:true,width:600,height:400,screenshot:readFileSync('/tmp/tapsaath-safe-test.jpg').toString('base64')};
const req=new Request('https://private.test/api/guide',{method:'POST',headers:{Authorization:'Bearer '+values.PRIVATE_ACCESS_TOKEN,'Content-Type':'application/json'},body:JSON.stringify(payload)});
const metadata=await fetch('https://generativelanguage.googleapis.com/v1beta/models/'+env.GEMINI_MODEL,{headers:{'x-goog-api-key':values.GEMINI_API_KEY}});
if(!metadata.ok)throw Error('Selected test model unavailable: '+metadata.status);
const result=await handle(req,env,async(url,options)=>{
 const response=await fetch(url,options);
 if(!response.ok){let details=await response.clone().text();for(const key of [values.GEMINI_API_KEY,values.PRIVATE_ACCESS_TOKEN,payload.screenshot])details=details.replaceAll(key,'[REDACTED]');console.log('Upstream diagnostic:',response.status,details.slice(0,1800));}
 return response;
});
const response=await result.json();console.log('Result:',result.status,response.next_instruction??response.error);
