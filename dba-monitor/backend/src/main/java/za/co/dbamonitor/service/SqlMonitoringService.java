package za.co.dbamonitor.service;
import java.sql.*;
import java.util.*;
import za.co.dbamonitor.dto.SqlConnectionRequest;
import org.springframework.stereotype.Service;
@Service
public class SqlMonitoringService {
 private Connection open(SqlConnectionRequest r) throws SQLException {
  String url = "jdbc:sqlserver://" + r.server() + ":" + r.port()
   + ";databaseName=" + r.database() + ";encrypt=true;trustServerCertificate=true;loginTimeout=10";
  return DriverManager.getConnection(url, r.username(), r.password());
 }
 public Map<String,Object> test(SqlConnectionRequest r) throws SQLException {
  try(Connection c=open(r); Statement s=c.createStatement();
      ResultSet rs=s.executeQuery("SELECT @@SERVERNAME serverName, DB_NAME() databaseName")) {
   rs.next(); Map<String,Object> m=new LinkedHashMap<>();
   m.put("success",true); m.put("message","Connection successful.");
   m.put("serverName",rs.getString("serverName")); m.put("databaseName",rs.getString("databaseName")); return m;
  }
 }
 public List<Map<String,Object>> rows(SqlConnectionRequest r,String sql) throws SQLException {
  try(Connection c=open(r); Statement s=c.createStatement(); ResultSet rs=s.executeQuery(sql)) {
   ResultSetMetaData md=rs.getMetaData(); int n=md.getColumnCount();
   List<Map<String,Object>> out=new ArrayList<>();
   while(rs.next()){ Map<String,Object> row=new LinkedHashMap<>();
    for(int i=1;i<=n;i++) row.put(md.getColumnLabel(i),rs.getObject(i)); out.add(row); }
   return out;
  }
 }
 public Map<String,Object> one(SqlConnectionRequest r,String sql) throws SQLException {
  List<Map<String,Object>> x=rows(r,sql); return x.isEmpty()?Map.of():x.get(0);
 }
}
