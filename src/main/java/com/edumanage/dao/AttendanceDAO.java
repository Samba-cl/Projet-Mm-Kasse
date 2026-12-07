package com.edumanage.dao;
import com.edumanage.config.Database;
import com.edumanage.model.Attendance;
import java.sql.*;
import java.util.*;
public class AttendanceDAO {
 public Map<Integer,Boolean> findBySession(int sessionId)throws SQLException{
  Map<Integer,Boolean> m=new HashMap<>();
  try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("SELECT student_id,present FROM presences WHERE session_id=?")){
   p.setInt(1,sessionId);try(ResultSet r=p.executeQuery()){while(r.next())m.put(r.getInt(1),r.getBoolean(2));}
  } return m;
 }
 public void saveAll(int sessionId,List<Attendance> rows)throws SQLException{
  String sql="INSERT INTO presences(session_id,student_id,present) VALUES(?,?,?) ON DUPLICATE KEY UPDATE present=VALUES(present)";
  try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement(sql)){
   for(Attendance a:rows){p.setInt(1,sessionId);p.setInt(2,a.studentId());p.setBoolean(3,a.present());p.addBatch();} p.executeBatch();
  }
 }
}
