(function(root){'use strict';
function validGTIN(code){if(!/^(\d{8}|\d{12}|\d{13}|\d{14})$/.test(code))return false;var sum=0;for(var i=code.length-2,weight=3;i>=0;i--,weight=4-weight)sum+=Number(code[i])*weight;return (sum+Number(code[code.length-1]))%10===0;}
function clean(code){return String(code||'').trim().replace(/[\s-]/g,'');}
function key(code){code=clean(code);if(validGTIN(code)){if(code.length===13&&code[0]==='0')return code.slice(1);if(code.length===14&&code.slice(0,2)==='00')return code.slice(2);}return code;}
function prepare(raw){if(raw&&Array.isArray(raw.items)&&Array.isArray(raw.categories)){raw={schemaVersion:1,program:raw.title,updatedAt:raw.updated,products:raw.items.map(function(r){return {name:r[0],barcode:r[2],category:raw.categories[r[1]]&&raw.categories[r[1]].name};})};}
if(!raw||raw.schemaVersion!==1||typeof raw.program!=='string'||!raw.program.trim()||!/^\d{4}-\d{2}-\d{2}$/.test(raw.updatedAt)||!Array.isArray(raw.products)||!raw.products.length)throw Error('Invalid list format. Keep the previous list.');
if(raw.program!=='Chasdei Slotfina')throw Error('This list belongs to a different program.');
var date=new Date(raw.updatedAt+'T12:00:00Z');if(!Number.isFinite(date.getTime())||date.toISOString().slice(0,10)!==raw.updatedAt)throw Error('Invalid list date.');
var index=new Map();raw.products.forEach(function(p){if(!p||typeof p.barcode!=='string'||!/^\d{4,32}$/.test(p.barcode)||typeof p.name!=='string'||!p.name.trim()||typeof p.category!=='string')throw Error('Invalid product entry.');var k=key(p.barcode);if(!index.has(k))index.set(k,[]);index.get(k).push(p);});return {data:raw,index:index};}
function lookup(prepared,input){var code=clean(input);if(!/^\d{4,32}$/.test(code))return {status:'invalid',code:code,products:[]};var products=prepared.index.get(key(code))||[];return {status:products.length?(validGTIN(code)&&products.every(function(p){return validGTIN(p.barcode);})?'found':'review'):'unknown',code:code,products:products};}
var api={validGTIN:validGTIN,clean:clean,key:key,prepare:prepare,lookup:lookup};if(typeof module!=='undefined'&&module.exports)module.exports=api;else root.ListCore=api;
})(typeof window!=='undefined'?window:this);
