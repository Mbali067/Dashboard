import {useCallback,useEffect,useMemo,useState} from "react";
import {Activity,Server,Database,Cpu,HardDrive,Users,RefreshCw,Clock3,AlertTriangle,LayoutDashboard,Gauge,ShieldCheck} from "lucide-react";
import {ResponsiveContainer,PieChart,Pie,Cell,Tooltip} from "recharts";
import {getMonitoringData} from "../services/api";
import ConnectionForm from "../components/ConnectionForm";
import MetricCard from "../components/MetricCard";
import "../styles/Dashboard.css";

const endpoints=["overview","hardware-memory","long-running-queries","active-sessions","sql-agent-jobs","database-metrics","missing-indexes","wait-stats","blocking-sessions","top-queries","database-io","backup-status"];
const fmt=v=>v==null?"—":Number(v).toLocaleString();
function Table({title,rows,cols}){return <section className="panel table"><div className="panel-head"><div><h2>{title}</h2><p>{rows?.length||0} records returned</p></div></div><div className="scroll"><table><thead><tr>{cols.map(c=><th key={c[0]}>{c[1]}</th>)}</tr></thead><tbody>{rows?.length?rows.slice(0,15).map((r,i)=><tr key={i}>{cols.map(c=><td key={c[0]} title={String(r[c[0]]??"")}>{r[c[0]]==null?"—":String(r[c[0]])}</td>)}</tr>):<tr><td className="empty" colSpan={cols.length}>No records returned for this check.</td></tr>}</tbody></table></div></section>}
export default function Dashboard(){
 const [connection,setConnection]=useState(null),[data,setData]=useState({}),[loading,setLoading]=useState(false),[updated,setUpdated]=useState(null),[error,setError]=useState("");
 const load=useCallback(async c=>{if(!c)return;setLoading(true);setError("");const settled=await Promise.allSettled(endpoints.map(async e=>[e,await getMonitoringData(e,c)]));const next={},failed=[];settled.forEach((x,i)=>x.status==="fulfilled"?next[x.value[0]]=x.value[1]:failed.push(`${endpoints[i]}: ${x.reason?.response?.data?.message||x.reason?.message||"failed"}`));setData(next);setUpdated(new Date());if(failed.length)setError(`${failed.length} monitoring request(s) failed. ${failed[0]}`);setLoading(false);},[]);
 useEffect(()=>{if(connection)load(connection)},[connection,load]);
 const overview=data.overview||{},dbs=data["database-metrics"]||[],sessions=data["active-sessions"]||[],long=data["long-running-queries"]||[],blocking=data["blocking-sessions"]||[],memory=(data["hardware-memory"]||[])[0]||{};
 const states=useMemo(()=>Object.entries(dbs.reduce((a,d)=>{let k=d.state||"Unknown";a[k]=(a[k]||0)+1;return a},{})).map(([name,value])=>({name,value})),[dbs]);
 const mem=memory.totalPhysicalMemoryMB==null?[]:[{name:"Available",value:Number(memory.availablePhysicalMemoryMB||0)},{name:"Used",value:Math.max(0,Number(memory.totalPhysicalMemoryMB)-Number(memory.availablePhysicalMemoryMB||0))}];
 const nav=[["Overview","overview",LayoutDashboard],["Databases","databases",Database],["Performance","performance",Gauge],["Sessions","sessions",Users],["Backups","backups",ShieldCheck]];
 return <div className="shell"><aside className="sidebar"><div className="brand"><span><Activity/></span><div><b>DBA Monitor</b><small>SQL SERVER INSIGHTS</small></div></div><p className="nav-label">WORKSPACE</p><nav>{nav.map(([t,id,I])=><a href={`#${id}`} key={id}><I size={17}/>{t}</a>)}</nav><div className="side-foot"><i className={connection?"live":""}/><div><b>{connection?"Instance connected":"No active connection"}</b><small>{connection?`${connection.server}:${connection.port}`:"Connect to begin"}</small></div></div></aside>
 <main><header className="topbar"><div><span className="eyebrow">DATABASE OPERATIONS</span><h1>Server overview</h1></div><div className="top-right"><small>{updated?`Updated ${updated.toLocaleTimeString()}`:"Awaiting data"}</small><button className="refresh" disabled={!connection||loading} onClick={()=>load(connection)}><RefreshCw size={15}/>{loading?"Refreshing":"Refresh"}</button></div></header>
 <section className="hero" id="overview"><div><span className="eyebrow">● {connection?"LIVE CONNECTION":"MONITORING WORKSPACE"}</span><h2>{overview.serverName||"Your SQL Server at a glance"}</h2><p>{overview.edition||"Connect an instance to view health, performance and database activity."}</p></div><Server size={54}/></section>
 <ConnectionForm onConnect={setConnection} connected={!!connection}/>
 {error&&<div className="error"><AlertTriangle size={17}/>{error}</div>}
 <div className="section-title"><div><span className="eyebrow">AT A GLANCE</span><h2>Instance metrics</h2></div><small>{loading?"Refreshing data…":"Live API results"}</small></div>
 <section className="metrics">
 <MetricCard icon={Database} label="Databases" value={connection?fmt(dbs.length):"—"} detail="Visible to monitoring login"/>
 <MetricCard icon={Users} label="Active sessions" value={connection?fmt(sessions.length):"—"} detail="User sessions"/>
 <MetricCard icon={Clock3} label="Long-running queries" value={connection?fmt(long.length):"—"} detail="30 seconds or longer"/>
 <MetricCard icon={AlertTriangle} label="Blocking sessions" value={connection?fmt(blocking.length):"—"} detail="Currently blocked requests"/>
 <MetricCard icon={Cpu} label="Host memory" value={memory.totalPhysicalMemoryMB==null?"—":`${(Number(memory.totalPhysicalMemoryMB)/1024).toFixed(1)} GB`} detail={memory.systemMemoryState||"Physical memory"}/>
 <MetricCard icon={HardDrive} label="Missing indexes" value={connection?fmt((data["missing-indexes"]||[]).length):"—"} detail="DMV recommendations"/>
 </section>
 <div className="section-title" id="databases"><div><span className="eyebrow">DATABASE HEALTH</span><h2>Database insights</h2></div></div>
 <div className="charts">
 <section className="panel"><div className="panel-head"><div><h2>Database state</h2><p>Database count by current state</p></div></div>{states.length?<div className="chart"><ResponsiveContainer width="100%" height={225}><PieChart><Pie data={states} dataKey="value" nameKey="name" innerRadius={58} outerRadius={84} paddingAngle={4}>{states.map((x,i)=><Cell key={x.name} fill={["#61a8ff","#39c6a5","#f4b860","#e87878"][i%4]}/>)}</Pie><Tooltip/></PieChart></ResponsiveContainer><div className="legend">{states.map((s,i)=><span key={s.name}><i style={{background:["#61a8ff","#39c6a5","#f4b860","#e87878"][i%4]}}/>{s.name} <b>{s.value}</b></span>)}</div></div>:<p className="empty-chart">Connect to load database states.</p>}</section>
 <section className="panel"><div className="panel-head"><div><h2>Host memory</h2><p>Available versus used physical memory</p></div></div>{mem.length?<div className="chart"><ResponsiveContainer width="100%" height={225}><PieChart><Pie data={mem} dataKey="value" nameKey="name" innerRadius={58} outerRadius={84} paddingAngle={4}>{mem.map((x,i)=><Cell key={x.name} fill={i?"#617ba5":"#39c6a5"}/>)}</Pie><Tooltip formatter={v=>`${fmt(v)} MB`}/></PieChart></ResponsiveContainer><div className="legend"><span><i style={{background:"#39c6a5"}}/>Available <b>{fmt(memory.availablePhysicalMemoryMB)} MB</b></span><span><i style={{background:"#617ba5"}}/>Total <b>{fmt(memory.totalPhysicalMemoryMB)} MB</b></span></div></div>:<p className="empty-chart">Memory data appears after connection.</p>}</section>
 </div>
 <div className="section-title" id="performance"><div><span className="eyebrow">QUERY & RESOURCE HEALTH</span><h2>Performance insights</h2></div></div>
 <div className="tables"><Table title="Top cached queries by CPU" rows={data["top-queries"]} cols={[["databaseName","Database"],["executionCount","Executions"],["totalCpuMs","Total CPU ms"],["totalLogicalReads","Logical reads"],["lastExecutionTime","Last execution"]]}/><Table title="Wait statistics" rows={data["wait-stats"]} cols={[["waitType","Wait type"],["waitingTasksCount","Tasks"],["waitTimeMs","Wait ms"],["waitPercent","%"]]}/></div>
 <div className="section-title" id="sessions"><div><span className="eyebrow">CURRENT WORKLOAD</span><h2>Sessions & activity</h2></div></div>
 <div className="tables"><Table title="Long-running queries" rows={long} cols={[["sessionId","Session"],["loginName","Login"],["databaseName","Database"],["durationSeconds","Duration sec"],["status","Status"]]}/><Table title="Blocking sessions" rows={blocking} cols={[["blockedSessionId","Blocked"],["blockingSessionId","Blocker"],["databaseName","Database"],["waitType","Wait type"],["waitTimeMs","Wait ms"]]}/></div>
 <Table title="Active user sessions" rows={sessions} cols={[["sessionId","Session"],["loginName","Login"],["hostName","Host"],["databaseName","Database"],["status","Status"],["command","Command"]]}/>
 <div className="section-title"><div><span className="eyebrow">DATABASE MAINTENANCE</span><h2>Health & maintenance</h2></div></div>
 <div className="tables"><Table title="Missing index recommendations" rows={data["missing-indexes"]} cols={[["databaseName","Database"],["tableName","Table"],["avgUserImpact","Impact %"],["userSeeks","Seeks"],["equalityColumns","Equality columns"]]}/><Table title="Database file I/O" rows={data["database-io"]} cols={[["databaseName","Database"],["logicalFileName","File"],["fileType","Type"],["reads","Reads"],["writes","Writes"],["avgReadStallMs","Read stall ms"]]}/></div>
 <div className="tables" id="backups"><Table title="Latest backup status" rows={data["backup-status"]} cols={[["databaseName","Database"],["backupType","Type"],["backupFinishDate","Finished"],["backupSizeMB","Size MB"],["backupDevice","Device"]]}/><Table title="SQL Server Agent job history" rows={data["sql-agent-jobs"]} cols={[["jobName","Job"],["lastRunDateTime","Last run"],["lastRunStatus","Status"],["message","Message"]]}/></div>
 <footer><b><Activity size={16}/> DBA Monitor</b><span>Read-only SQL Server monitoring</span><span>{overview.sqlServerVersion?`SQL Server ${overview.sqlServerVersion}`:"No server selected"}</span></footer>
 </main></div>;
}
