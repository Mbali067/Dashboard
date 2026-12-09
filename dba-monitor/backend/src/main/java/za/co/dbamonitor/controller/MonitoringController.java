package za.co.dbamonitor.controller;

import java.sql.SQLException;
import java.util.*;
import jakarta.validation.Valid;
import za.co.dbamonitor.dto.SqlConnectionRequest;
import za.co.dbamonitor.service.SqlMonitoringService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class MonitoringController {
 private final SqlMonitoringService service;
 public MonitoringController(SqlMonitoringService service){this.service=service;}

 @PostMapping("/connections/test")
 public Map<String,Object> test(@Valid @RequestBody SqlConnectionRequest r){try{return service.test(r);}catch(SQLException e){throw error(e);}}

 @PostMapping("/monitoring/overview")
 public Map<String,Object> overview(@Valid @RequestBody SqlConnectionRequest r){return one(r,
  "SELECT @@SERVERNAME serverName, CAST(SERVERPROPERTY('ProductVersion') AS nvarchar(128)) sqlServerVersion, CAST(SERVERPROPERTY('Edition') AS nvarchar(256)) edition, DB_NAME() databaseName, SYSUTCDATETIME() serverUtcTime, (SELECT sqlserver_start_time FROM sys.dm_os_sys_info) sqlServerStartTime");}

 @PostMapping("/monitoring/hardware-memory")
 public List<Map<String,Object>> memory(@Valid @RequestBody SqlConnectionRequest r){return rows(r,
  "SELECT total_physical_memory_kb/1024 totalPhysicalMemoryMB, available_physical_memory_kb/1024 availablePhysicalMemoryMB, system_memory_state_desc systemMemoryState, (SELECT physical_memory_kb/1024 FROM sys.dm_os_sys_info) sqlServerPhysicalMemoryMB, committed_kb/1024 committedMemoryMB, committed_target_kb/1024 committedTargetMB FROM sys.dm_os_sys_memory");}

 @PostMapping("/monitoring/long-running-queries")
 public List<Map<String,Object>> longQueries(@Valid @RequestBody SqlConnectionRequest r){return rows(r,
  "SELECT TOP(50) r.session_id sessionId,s.login_name loginName,DB_NAME(r.database_id) databaseName,r.status,r.command,r.start_time startTime,DATEDIFF(SECOND,r.start_time,SYSDATETIME()) durationSeconds,r.cpu_time cpuTimeMs,r.logical_reads logicalReads,t.text queryText FROM sys.dm_exec_requests r JOIN sys.dm_exec_sessions s ON r.session_id=s.session_id OUTER APPLY sys.dm_exec_sql_text(r.sql_handle)t WHERE r.session_id<>@@SPID AND DATEDIFF(SECOND,r.start_time,SYSDATETIME())>=30 ORDER BY durationSeconds DESC");}

 @PostMapping("/monitoring/active-sessions")
 public List<Map<String,Object>> sessions(@Valid @RequestBody SqlConnectionRequest r){return rows(r,
  "SELECT s.session_id sessionId,s.login_name loginName,s.host_name hostName,s.program_name programName,s.status,s.login_time loginTime,s.last_request_start_time lastRequestStartTime,s.last_request_end_time lastRequestEndTime,DB_NAME(COALESCE(r.database_id,s.database_id)) databaseName,r.command,r.wait_type waitType,r.cpu_time cpuTimeMs FROM sys.dm_exec_sessions s LEFT JOIN sys.dm_exec_requests r ON s.session_id=r.session_id WHERE s.is_user_process=1 ORDER BY s.session_id");}

 @PostMapping("/monitoring/sql-agent-jobs")
 public List<Map<String,Object>> jobs(@Valid @RequestBody SqlConnectionRequest r){return rows(r,
  "SELECT TOP(100) j.name jobName,h.step_name stepName,msdb.dbo.agent_datetime(h.run_date,h.run_time) lastRunDateTime,CASE h.run_status WHEN 0 THEN 'Failed' WHEN 1 THEN 'Succeeded' WHEN 2 THEN 'Retry' WHEN 3 THEN 'Cancelled' WHEN 4 THEN 'In progress' ELSE 'Unknown' END lastRunStatus,h.message FROM msdb.dbo.sysjobs j LEFT JOIN msdb.dbo.sysjobhistory h ON j.job_id=h.job_id WHERE h.instance_id=(SELECT MAX(h2.instance_id) FROM msdb.dbo.sysjobhistory h2 WHERE h2.job_id=j.job_id) ORDER BY lastRunDateTime DESC");}

 @PostMapping("/monitoring/database-metrics")
 public List<Map<String,Object>> databases(@Valid @RequestBody SqlConnectionRequest r){return rows(r,
  "SELECT d.name databaseName,d.state_desc state,d.recovery_model_desc recoveryModel,CAST(SUM(mf.size)*8.0/1024 AS decimal(18,2)) allocatedSizeMB,d.compatibility_level compatibilityLevel,d.create_date createDate FROM sys.databases d LEFT JOIN sys.master_files mf ON d.database_id=mf.database_id GROUP BY d.name,d.state_desc,d.recovery_model_desc,d.compatibility_level,d.create_date ORDER BY d.name");}

 @PostMapping("/monitoring/missing-indexes")
 public List<Map<String,Object>> missingIndexes(@Valid @RequestBody SqlConnectionRequest r){return rows(r,
  "SELECT TOP(100) DB_NAME(mid.database_id) databaseName,OBJECT_NAME(mid.object_id,mid.database_id) tableName,migs.avg_user_impact avgUserImpact,migs.user_seeks userSeeks,migs.user_scans userScans,mid.equality_columns equalityColumns,mid.inequality_columns inequalityColumns,mid.included_columns includedColumns FROM sys.dm_db_missing_index_group_stats migs JOIN sys.dm_db_missing_index_groups mig ON migs.group_handle=mig.index_group_handle JOIN sys.dm_db_missing_index_details mid ON mig.index_handle=mid.index_handle ORDER BY migs.avg_user_impact DESC");}

 @PostMapping("/monitoring/wait-stats")
 public List<Map<String,Object>> waits(@Valid @RequestBody SqlConnectionRequest r){return rows(r,
  "SELECT TOP(20) wait_type waitType,waiting_tasks_count waitingTasksCount,wait_time_ms waitTimeMs,signal_wait_time_ms signalWaitTimeMs,CAST(100.0*wait_time_ms/SUM(wait_time_ms) OVER() AS decimal(6,2)) waitPercent FROM sys.dm_os_wait_stats WHERE wait_type NOT LIKE 'SLEEP%' AND wait_type NOT IN ('BROKER_EVENTHANDLER','BROKER_RECEIVE_WAITFOR','BROKER_TASK_STOP','BROKER_TO_FLUSH','SQLTRACE_BUFFER_FLUSH','CLR_AUTO_EVENT','CLR_MANUAL_EVENT','LAZYWRITER_SLEEP','RESOURCE_QUEUE','XE_TIMER_EVENT','XE_DISPATCHER_WAIT','LOGMGR_QUEUE','CHECKPOINT_QUEUE','REQUEST_FOR_DEADLOCK_SEARCH') ORDER BY wait_time_ms DESC");}

 @PostMapping("/monitoring/blocking-sessions")
 public List<Map<String,Object>> blocking(@Valid @RequestBody SqlConnectionRequest r){return rows(r,
  "SELECT r.session_id blockedSessionId,r.blocking_session_id blockingSessionId,DB_NAME(r.database_id) databaseName,r.wait_type waitType,r.wait_time waitTimeMs,s.login_name loginName,s.host_name hostName,t.text queryText FROM sys.dm_exec_requests r JOIN sys.dm_exec_sessions s ON r.session_id=s.session_id OUTER APPLY sys.dm_exec_sql_text(r.sql_handle)t WHERE r.blocking_session_id<>0 ORDER BY r.wait_time DESC");}

 @PostMapping("/monitoring/top-queries")
 public List<Map<String,Object>> topQueries(@Valid @RequestBody SqlConnectionRequest r){return rows(r,
  "SELECT TOP(20) qs.execution_count executionCount,CAST(qs.total_worker_time/1000.0 AS decimal(18,2)) totalCpuMs,CAST(qs.total_elapsed_time/1000.0 AS decimal(18,2)) totalElapsedMs,qs.total_logical_reads totalLogicalReads,qs.last_execution_time lastExecutionTime,DB_NAME(st.dbid) databaseName,st.text queryText FROM sys.dm_exec_query_stats qs CROSS APPLY sys.dm_exec_sql_text(qs.sql_handle)st ORDER BY qs.total_worker_time DESC");}

 @PostMapping("/monitoring/database-io")
 public List<Map<String,Object>> databaseIo(@Valid @RequestBody SqlConnectionRequest r){return rows(r,
  "SELECT DB_NAME(vfs.database_id) databaseName,mf.name logicalFileName,mf.type_desc fileType,mf.physical_name physicalName,vfs.num_of_reads reads,vfs.num_of_writes writes,CAST(vfs.io_stall_read_ms/NULLIF(vfs.num_of_reads,0) AS decimal(18,2)) avgReadStallMs,CAST(vfs.io_stall_write_ms/NULLIF(vfs.num_of_writes,0) AS decimal(18,2)) avgWriteStallMs,vfs.size_on_disk_bytes/1024/1024 sizeOnDiskMB FROM sys.dm_io_virtual_file_stats(NULL,NULL)vfs JOIN sys.master_files mf ON vfs.database_id=mf.database_id AND vfs.file_id=mf.file_id ORDER BY (vfs.io_stall_read_ms+vfs.io_stall_write_ms) DESC");}

 @PostMapping("/monitoring/backup-status")
 public List<Map<String,Object>> backups(@Valid @RequestBody SqlConnectionRequest r){return rows(r,
  "WITH x AS (SELECT bs.database_name,bs.type,bs.backup_start_date,bs.backup_finish_date,bs.backup_size,bs.compressed_backup_size,bs.is_copy_only,bmf.physical_device_name,ROW_NUMBER() OVER(PARTITION BY bs.database_name,bs.type ORDER BY bs.backup_finish_date DESC) rn FROM msdb.dbo.backupset bs LEFT JOIN msdb.dbo.backupmediafamily bmf ON bs.media_set_id=bmf.media_set_id) SELECT database_name databaseName,CASE type WHEN 'D' THEN 'Full' WHEN 'I' THEN 'Differential' WHEN 'L' THEN 'Log' ELSE type END backupType,backup_start_date backupStartDate,backup_finish_date backupFinishDate,CAST(backup_size/1048576.0 AS decimal(18,2)) backupSizeMB,CAST(compressed_backup_size/1048576.0 AS decimal(18,2)) compressedSizeMB,is_copy_only copyOnly,physical_device_name backupDevice FROM x WHERE rn=1 ORDER BY database_name,backupType");}

 private List<Map<String,Object>> rows(SqlConnectionRequest r,String q){try{return service.rows(r,q);}catch(SQLException e){throw error(e);}}
 private Map<String,Object> one(SqlConnectionRequest r,String q){try{return service.one(r,q);}catch(SQLException e){throw error(e);}}
 private ResponseStatusException error(SQLException e){return new ResponseStatusException(HttpStatus.BAD_REQUEST,"SQL Server request failed: "+e.getMessage(),e);}
}
