import {useState} from "react";
import {Eye,EyeOff,PlugZap} from "lucide-react";
import {testConnection} from "../services/api";
export default function ConnectionForm({onConnect,connected}){
 const [form,setForm]=useState({server:"localhost",port:1433,database:"master",username:"",password:""});
 const [busy,setBusy]=useState(false),[message,setMessage]=useState(""),[ok,setOk]=useState(false),[show,setShow]=useState(false);
 function change(e){const {name,value}=e.target;setForm(p=>({...p,[name]:name==="port"?Number(value):value}));}
 async function submit(e){e.preventDefault();setBusy(true);setMessage("");setOk(false);try{const result=await testConnection(form);if(result?.success===false)throw Error(result.message||"Connection failed");setOk(true);setMessage(`Connected to ${result.serverName||form.server} · ${result.databaseName||form.database}`);onConnect(form);}catch(err){setMessage(err.response?.data?.message||err.message||"Connection failed");}finally{setBusy(false);}}
 return <section className="panel connection" id="connection"><div className="panel-head"><div><span className="eyebrow">SQL SERVER CONNECTION</span><h2>Connect your instance</h2><p>Use a SQL login with the monitoring permissions required by each check.</p></div><span className={connected?"state connected":"state"}>● {connected?"Connected":"Not connected"}</span></div>
 <form className="form-grid" onSubmit={submit}>
 {["server","port","database","username"].map(k=><label key={k}>{({server:"Server name",port:"TCP port",database:"Database",username:"SQL username"})[k]}<input name={k} type={k==="port"?"number":"text"} value={form[k]} onChange={change} required/></label>)}
 <label>SQL password<div className="password"><input name="password" type={show?"text":"password"} value={form.password} onChange={change} required/><button type="button" onClick={()=>setShow(!show)}>{show?<EyeOff size={16}/>:<Eye size={16}/>}</button></div></label>
 <button className="primary" disabled={busy}><PlugZap size={16}/>{busy?"Testing connection…":"Test connection"}</button>
 </form>{message&&<p className={ok?"success":"failure"}>{message}</p>}</section>
}
