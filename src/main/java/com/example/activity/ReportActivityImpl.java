package com.example.activity;

import com.example.model.MonthlyVolumes;
import com.example.model.MonthlyVolumes.MonthEntry;
import com.example.model.PeakHours;
import com.example.model.PeakHours.HourEntry;
import com.example.model.ReportRequest;
import com.example.model.ZoneFareStats;
import com.example.model.ZoneFareStats.ZoneEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ReportActivityImpl implements ReportActivity {

    private static final Logger logger = LoggerFactory.getLogger(ReportActivityImpl.class);
    private static final String TABLE = "yellow_tripdata";

    private final DataSource dataSource;

    public ReportActivityImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public MonthlyVolumes computeMonthlyVolumes(ReportRequest request) {
        logger.info("Starting computeMonthlyVolumes");
        String sql = String.format(
                "SELECT toYYYYMM(tpep_pickup_datetime) AS month, count() AS trips, sum(total_amount) AS revenue " +
                "FROM %s WHERE tpep_pickup_datetime >= '%s' AND tpep_pickup_datetime < '%s' " +
                "GROUP BY month ORDER BY month",
                TABLE, request.startDate(), request.endDate());

        List<MonthEntry> entries = new ArrayList<>();

        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                entries.add(new MonthEntry(
                        rs.getInt("month"),
                        rs.getLong("trips"),
                        rs.getDouble("revenue")));
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to compute monthly volumes", e);
        }
        logger.info("Finishing computing monthly volumes: {} months", entries.size());
        return new MonthlyVolumes(entries);
    }

    @Override
    public ZoneFareStats computeZoneFareStats(ReportRequest request) {
        logger.info("Starting computeZoneFareStats");
        String sql = String.format(
                "SELECT PULocationID, count() AS trips, avg(fare_amount) AS avg_fare, avg(trip_distance) AS avg_distance " +
                "FROM %s WHERE tpep_pickup_datetime >= '%s' AND tpep_pickup_datetime < '%s' " +
                "GROUP BY PULocationID ORDER BY trips DESC",
                TABLE, request.startDate(), request.endDate());


        List<ZoneEntry> entries = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                entries.add(new ZoneEntry(
                        rs.getInt("PULocationID"),
                        rs.getLong("trips"),
                        rs.getDouble("avg_fare"),
                        rs.getDouble("avg_distance")));
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to compute zone fare stats", e);
        }
        logger.info("Finishing computing zone fare stats: {} zones", entries.size());
        return new ZoneFareStats(entries);
    }

    @Override
    public PeakHours computePeakHours(ReportRequest request) {
        logger.info("Starting computePeakHours");
        String sql = String.format(
                "SELECT toHour(tpep_pickup_datetime) AS hour, toDayOfWeek(tpep_pickup_datetime) AS dow, count() AS trips " +
                "FROM %s WHERE tpep_pickup_datetime >= '%s' AND tpep_pickup_datetime < '%s' " +
                "GROUP BY hour, dow ORDER BY hour, dow",
                TABLE, request.startDate(), request.endDate());

        List<HourEntry> entries = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                entries.add(new HourEntry(
                        rs.getInt("hour"),
                        rs.getInt("dow"),
                        rs.getLong("trips")));
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to compute peak hours", e);
        }
        logger.info("Finishing computing peak hours: {} entries", entries.size());
        return new PeakHours(entries);
    }
}
