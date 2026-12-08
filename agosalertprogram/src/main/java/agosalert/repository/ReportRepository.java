package agosalert.repository;

import agosalert.model.AdminReport;
import agosalert.model.WeatherAlert.Level;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class ReportRepository {
    private final DatabaseConnector db;

    public ReportRepository(DatabaseConnector db) {
        this.db = db;
        String ddl = "CREATE TABLE IF NOT EXISTS admin_reports ("
                + " id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " report_date TEXT NOT NULL,"
                + " all_day INTEGER NOT NULL DEFAULT 1,"
                + " start_time TEXT,"
                + " end_time TEXT,"
                + " level TEXT NOT NULL,"
                + " title TEXT NOT NULL,"
                + " message TEXT NOT NULL,"
                + " author TEXT NOT NULL,"
                + " updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP)";
        try (Connection c = db.getConnection(); Statement s = c.createStatement()) {
            s.execute(ddl);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean save(AdminReport r) {
        String sql = r.id() == 0
                ? "INSERT INTO admin_reports(report_date, all_day, start_time, end_time, level, title, message, author) VALUES(?,?,?,?,?,?,?,?)"
                : "UPDATE admin_reports SET report_date=?, all_day=?, start_time=?, end_time=?, level=?, title=?, message=?, author=?, updated_at=CURRENT_TIMESTAMP WHERE id=?";
        try (Connection c = db.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, r.date().toString());
            p.setInt(2, r.allDay() ? 1 : 0);
            p.setString(3, r.allDay() || r.start() == null ? null : r.start().toString());
            p.setString(4, r.allDay() || r.end() == null ? null : r.end().toString());
            p.setString(5, r.level().name());
            p.setString(6, r.title());
            p.setString(7, r.message());
            p.setString(8, r.author());
            if (r.id() != 0) p.setInt(9, r.id());
            return p.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean delete(int id) {
        String sql = "DELETE FROM admin_reports WHERE id=?";
        try (Connection c = db.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, id);
            return p.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<AdminReport> forDate(LocalDate d) {
        return query("SELECT * FROM admin_reports WHERE report_date = ? ORDER BY all_day DESC, start_time, id", d.toString());
    }

    public List<AdminReport> getAll() {
        List<AdminReport> out = new ArrayList<>();
        String sql = "SELECT * FROM admin_reports ORDER BY report_date DESC, id DESC";
        try (Connection c = db.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                boolean allDay = rs.getInt("all_day") == 1;
                String startStr = rs.getString("start_time");
                String endStr = rs.getString("end_time");
                out.add(new AdminReport(
                        rs.getInt("id"),
                        LocalDate.parse(rs.getString("report_date")),
                        allDay,
                        allDay || startStr == null ? null : LocalTime.parse(startStr),
                        allDay || endStr == null ? null : LocalTime.parse(endStr),
                        Level.valueOf(rs.getString("level")),
                        rs.getString("title"),
                        rs.getString("message"),
                        rs.getString("author")
                ));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return out;
    }

    private List<AdminReport> query(String sql, String arg) {
        List<AdminReport> out = new ArrayList<>();
        try (Connection c = db.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, arg);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    boolean allDay = rs.getInt("all_day") == 1;
                    String startStr = rs.getString("start_time");
                    String endStr = rs.getString("end_time");
                    out.add(new AdminReport(
                            rs.getInt("id"),
                            LocalDate.parse(rs.getString("report_date")),
                            allDay,
                            allDay || startStr == null ? null : LocalTime.parse(startStr),
                            allDay || endStr == null ? null : LocalTime.parse(endStr),
                            Level.valueOf(rs.getString("level")),
                            rs.getString("title"),
                            rs.getString("message"),
                            rs.getString("author")
                    ));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return out;
    }
}