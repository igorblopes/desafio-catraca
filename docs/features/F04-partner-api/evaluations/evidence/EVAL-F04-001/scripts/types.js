// CT-F04-011: tipos JSON das respostas de CT-F04-001 (listagem), 003 (compra) e 004 (consulta)
const fs=require("fs");const rd=f=>JSON.parse(fs.readFileSync(f,"utf8").split("\nHTTP")[0]);
const list=rd(process.argv[2]), buy=rd(process.argv[3]), tk=rd(process.argv[4]); const db=JSON.parse(process.argv[5]);
const isInt=v=>typeof v==="number"&&Number.isInteger(v); const isStr=v=>typeof v==="string";
const iso=/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(\.\d+)?(Z|[+-]\d{2}:\d{2})$/;
let ok=true; const chk=(n,c,v)=>{console.log((c?"ok  ":"FAIL"),n,JSON.stringify(v),typeof v);if(!c)ok=false;};
for(const e of list){console.log("-- evento",e.id);chk("id string",isStr(e.id),e.id);chk("name string",isStr(e.name),e.name);chk("priceCents inteiro",isInt(e.priceCents),e.priceCents);chk("availableSeats inteiro",isInt(e.availableSeats),e.availableSeats);
 chk("startsAt string ISO-8601 com deslocamento explícito",isStr(e.startsAt)&&iso.test(e.startsAt),e.startsAt);
 const d=db[e.id]; chk("startsAt == starts_at do banco (mesmo instante; banco "+d+")",d&&Date.parse(e.startsAt)===Date.parse(d),e.startsAt);}
console.log("-- compra");chk("ticketId string",isStr(buy.ticketId),buy.ticketId);chk("code string",isStr(buy.code),buy.code);chk("status string",isStr(buy.status),buy.status);
console.log("-- consulta");for(const k of ["ticketId","code","eventId","status"])chk(k+" string",isStr(tk[k]),tk[k]);chk("checkedIn booleano",typeof tk.checkedIn==="boolean",tk.checkedIn);
console.log("RESULTADO:",ok?"todos os tipos conformes":"DIVERGÊNCIA");
