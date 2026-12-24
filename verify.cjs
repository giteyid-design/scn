const assert=require('node:assert/strict');
const fs=require('node:fs');
const core=require('./app/src/main/assets/core.js');
const raw=JSON.parse(fs.readFileSync(__dirname+'/app/src/main/assets/bundled-list.json','utf8'));
const p=core.prepare(raw);
assert.equal(p.data.products.length,4118);
for(const product of raw.products){const result=core.lookup(p,product.barcode);assert.ok(result.products.includes(product));assert.equal(result.status,core.validGTIN(product.barcode)&&result.products.every(x=>core.validGTIN(x.barcode))?'found':'review');}
const known='732973000939';
assert.equal(core.lookup(p,known).status,'found');
assert.equal(core.lookup(p,'0'+known).status,'found');
assert.equal(core.lookup(p,'00'+known).status,'found');
assert.equal(core.lookup(p,' 732973-000939 ').status,'found');
assert.equal(core.lookup(p,'000000000000').status,'unknown');
assert.equal(core.lookup(p,'text').status,'invalid');
assert.equal(core.key('08149680212180'),'08149680212180'); // Invalid codes must not be silently repaired.
assert.throws(()=>core.prepare({...raw,products:[]}));
assert.throws(()=>core.prepare({...raw,program:'Another program'}));
assert.throws(()=>core.prepare({...raw,updatedAt:'2026-02-31'}));
assert.throws(()=>core.prepare({...raw,products:[{name:'x',barcode:123,category:'x'}]}));
const legacy={title:raw.program,updated:raw.updatedAt,categories:[{name:'Fish'}],items:[['Fish',0,known]]};
assert.equal(core.lookup(core.prepare(legacy),known).status,'found');
console.log('PASS: all 4,118 entries; leading zeros; UPC/EAN equivalents; duplicates; unknown/invalid codes; malformed updates; original source format.');
