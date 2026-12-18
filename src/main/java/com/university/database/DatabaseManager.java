package com.university.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

/**
 * Manages SQLite JDBC connections, schema creation, and idempotent initial seeding for {@code university.db}.
 * Design pattern: None (persistence layer utility, not one of the 5 required design patterns).
 */
public final class DatabaseManager {

    public static final String DEFAULT_URL = "jdbc:sqlite:university.db";

    private static volatile String jdbcUrl = DEFAULT_URL;

    private static final String CREATE_STUDENTS_SQL = """
            CREATE TABLE IF NOT EXISTS students (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                email TEXT NOT NULL,
                type TEXT NOT NULL,
                thesis_topic TEXT
            )
            """;

    private static final String CREATE_COURSES_SQL = """
            CREATE TABLE IF NOT EXISTS courses (
                code TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                credit_hours INTEGER NOT NULL,
                capacity INTEGER NOT NULL,
                type TEXT NOT NULL,
                lab_hours INTEGER
            )
            """;

    private static final String CREATE_ENROLLMENTS_SQL = """
            CREATE TABLE IF NOT EXISTS enrollments (
                student_id TEXT NOT NULL,
                course_code TEXT NOT NULL,
                PRIMARY KEY (student_id, course_code),
                FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
                FOREIGN KEY (course_code) REFERENCES courses(code) ON DELETE CASCADE
            )
            """;

    private static final String CREATE_GRADES_SQL = """
            CREATE TABLE IF NOT EXISTS grades (
                student_id TEXT NOT NULL,
                course_code TEXT NOT NULL,
                assignments REAL NOT NULL,
                midterm REAL NOT NULL,
                final_exam REAL NOT NULL,
                PRIMARY KEY (student_id, course_code),
                FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
                FOREIGN KEY (course_code) REFERENCES courses(code) ON DELETE CASCADE
            )
            """;

    private static final String CREATE_TIME_SLOTS_SQL = """
            CREATE TABLE IF NOT EXISTS time_slots (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                course_code TEXT NOT NULL,
                day TEXT NOT NULL,
                start_time TEXT NOT NULL,
                end_time TEXT NOT NULL,
                FOREIGN KEY (course_code) REFERENCES courses(code) ON DELETE CASCADE
            )
            """;

    private DatabaseManager() {
        // Utility class; prevent instantiation.
    }

    /**
     * Overrides the JDBC URL (useful for directing automated tests to an isolated database file).
     *
     * @param url non-blank SQLite JDBC URL
     */
    public static void setJdbcUrl(String url) {
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("JDBC URL must not be blank.");
        }
        jdbcUrl = url.trim();
    }

    /**
     * Returns the currently configured JDBC URL.
     *
     * @return active JDBC URL
     */
    public static String getJdbcUrl() {
        return jdbcUrl;
    }

    /**
     * Restores the JDBC URL to {@link #DEFAULT_URL}.
     */
    public static void resetJdbcUrl() {
        jdbcUrl = DEFAULT_URL;
    }

    /**
     * Opens a new SQLite connection with {@code PRAGMA foreign_keys = ON} enabled.
     *
     * @return open JDBC connection
     * @throws SQLException if a database connection error occurs
     */
    public static Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(jdbcUrl);
        try (PreparedStatement pragma = conn.prepareStatement("PRAGMA foreign_keys = ON")) {
            pragma.execute();
            return conn;
        } catch (SQLException ex) {
            conn.close();
            throw ex;
        }
    }

    /**
     * Creates all required database tables if missing and seeds initial sample data when both
     * {@code students} and {@code courses} are empty. Safe to invoke multiple times.
     */
    public static synchronized void initializeDatabase() {
        try (Connection conn = getConnection()) {
            executeDdl(conn, CREATE_STUDENTS_SQL);
            executeDdl(conn, CREATE_COURSES_SQL);
            executeDdl(conn, CREATE_ENROLLMENTS_SQL);
            executeDdl(conn, CREATE_GRADES_SQL);
            executeDdl(conn, CREATE_TIME_SLOTS_SQL);

            if (isStudentsEmpty(conn) && isCoursesEmpty(conn)) {
                seedInitialData(conn);
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to initialize database at " + jdbcUrl, ex);
        }
    }

    /**
     * Creates all required database tables if missing and seeds a rich Egyptian university demo
     * dataset (75 students, 13 courses, 21 time slots, ~205 valid enrollments, and bell-curve grades
     * across all 5 GPA buckets) when both {@code students} and {@code courses} are empty.
     * Safe to invoke on every application launch without duplicating rows.
     */
    public static synchronized void initializeDemoDatabase() {
        try (Connection conn = getConnection()) {
            executeDdl(conn, CREATE_STUDENTS_SQL);
            executeDdl(conn, CREATE_COURSES_SQL);
            executeDdl(conn, CREATE_ENROLLMENTS_SQL);
            executeDdl(conn, CREATE_GRADES_SQL);
            executeDdl(conn, CREATE_TIME_SLOTS_SQL);

            if (isStudentsEmpty(conn) && isCoursesEmpty(conn)) {
                seedRichDemoData(conn);
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Failed to initialize demo database at " + jdbcUrl, ex);
        }
    }

    private static void executeDdl(Connection conn, String sql) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.execute();
        }
    }

    private static boolean isStudentsEmpty(Connection conn) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("SELECT COUNT(*) FROM students");
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() && rs.getInt(1) == 0;
        }
    }

    private static boolean isCoursesEmpty(Connection conn) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("SELECT COUNT(*) FROM courses");
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() && rs.getInt(1) == 0;
        }
    }

    private static void seedInitialData(Connection conn) throws SQLException {
        boolean previousAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            seedStudents(conn);
            seedCourses(conn);
            seedTimeSlots(conn);
            conn.commit();
        } catch (SQLException ex) {
            conn.rollback();
            throw ex;
        } finally {
            conn.setAutoCommit(previousAutoCommit);
        }
    }

    private static void seedStudents(Connection conn) throws SQLException {
        String sql = "INSERT INTO students (id, name, email, type, thesis_topic) VALUES (?, ?, ?, ?, ?)";
        Object[][] students = {
                {"S101", "Alice Johnson", "alice.johnson@university.edu", "UNDERGRADUATE", null},
                {"S102", "Omar Hassan", "omar.hassan@university.edu", "UNDERGRADUATE", null},
                {"S201", "Sara Mansour", "sara.mansour@university.edu", "GRADUATE",
                        "Federated Learning for Healthcare"},
                {"S202", "Liam Carter", "liam.carter@university.edu", "GRADUATE",
                        "Formal Verification of Distributed Protocols"},
                {"S301", "Nadia Farouk", "nadia.farouk@university.edu", "PART_TIME", null}
        };
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (Object[] row : students) {
                stmt.setString(1, (String) row[0]);
                stmt.setString(2, (String) row[1]);
                stmt.setString(3, (String) row[2]);
                stmt.setString(4, (String) row[3]);
                if (row[4] == null) {
                    stmt.setNull(5, Types.VARCHAR);
                } else {
                    stmt.setString(5, (String) row[4]);
                }
                stmt.executeUpdate();
            }
        }
    }

    private static void seedCourses(Connection conn) throws SQLException {
        String sql = "INSERT INTO courses (code, title, credit_hours, capacity, type, lab_hours) VALUES (?, ?, ?, ?, ?, ?)";
        Object[][] courses = {
                {"CS101", "Data Structures", 3, 40, "CORE", null},
                {"CS201", "Software Engineering", 3, 35, "CORE", null},
                {"HUM105", "Ethics in Technology", 2, 30, "ELECTIVE", null},
                {"BUS210", "Project Management", 3, 30, "ELECTIVE", null},
                {"CS310", "Operating Systems Lab", 3, 25, "LAB", 2},
                {"CS320", "Computer Networks Lab", 3, 20, "LAB", 3}
        };
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (Object[] row : courses) {
                stmt.setString(1, (String) row[0]);
                stmt.setString(2, (String) row[1]);
                stmt.setInt(3, (Integer) row[2]);
                stmt.setInt(4, (Integer) row[3]);
                stmt.setString(5, (String) row[4]);
                if (row[5] == null) {
                    stmt.setNull(6, Types.INTEGER);
                } else {
                    stmt.setInt(6, (Integer) row[5]);
                }
                stmt.executeUpdate();
            }
        }
    }

    private static void seedTimeSlots(Connection conn) throws SQLException {
        String sql = "INSERT INTO time_slots (course_code, day, start_time, end_time) VALUES (?, ?, ?, ?)";
        // CS101 (Mon 09:00-10:30) intentionally overlaps CS310 (Mon 10:00-11:30) for conflict testing.
        String[][] slots = {
                {"CS101", "MONDAY", "09:00", "10:30"},
                {"CS101", "WEDNESDAY", "09:00", "10:30"},
                {"CS201", "TUESDAY", "10:00", "11:30"},
                {"CS201", "THURSDAY", "10:00", "11:30"},
                {"HUM105", "FRIDAY", "11:00", "12:30"},
                {"BUS210", "TUESDAY", "14:00", "15:30"},
                {"CS310", "MONDAY", "10:00", "11:30"},
                {"CS310", "WEDNESDAY", "13:00", "15:00"},
                {"CS320", "THURSDAY", "13:00", "15:00"},
                {"CS320", "FRIDAY", "14:00", "16:00"}
        };
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (String[] row : slots) {
                stmt.setString(1, row[0]);
                stmt.setString(2, row[1]);
                stmt.setString(3, row[2]);
                stmt.setString(4, row[3]);
                stmt.executeUpdate();
            }
        }
    }

    private static void seedRichDemoData(Connection conn) throws SQLException {
        boolean previousAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            seedRichStudents(conn);
            seedRichCourses(conn);
            seedRichTimeSlots(conn);
            seedRichEnrollmentsAndGrades(conn);
            conn.commit();
        } catch (SQLException ex) {
            conn.rollback();
            throw ex;
        } finally {
            conn.setAutoCommit(previousAutoCommit);
        }
    }

    private static void seedRichStudents(Connection conn) throws SQLException {
        String sql = "INSERT INTO students (id, name, email, type, thesis_topic) VALUES (?, ?, ?, ?, ?)";
        // 75 distinct Egyptian university students:
        // S001-S045 UNDERGRADUATE (45), S046-S063 GRADUATE (18), S064-S075 PART_TIME (12).
        String[] fullNames = {
                // 45 Undergraduates (S001 - S045)
                "Ahmed Hassan", "Mariam El-Sayed", "Youssef Ibrahim", "Nourhan Tarek", "Omar Khaled",
                "Salma Mahmoud", "Karim Mostafa", "Habiba Sherif", "Ziad Amr", "Hana Ashraf",
                "Mostafa Walid", "Farah Hesham", "Seif El-Din Adel", "Malak Ayman", "Abdelrahman Hany",
                "Yara Sameh", "Mohamed Essam", "Menna Allah Magdy", "Ali Emad", "Jana Wael",
                "Marwan Osama", "Rawan Nader", "Hazem Sherif", "Dalia Mohsen", "Kareem Ramy",
                "Laila Hossam", "Fares Alaa", "Nada Gamal", "Mazen Hatem", "Aya Medhat",
                "Tamer Reda", "Reem Ehab", "Adham Mamdouh", "Mai Raouf", "Belal Samir",
                "Shorouk Fathy", "Eyad Saber", "Esraa Mansour", "Yahia Lotfy", "Basma Galal",
                "Gasser Mohab", "Kholoud Atef", "Moaz Shady", "Rana Bassel", "Zeinab Ragab",
                // 18 Graduates (S046 - S063)
                "Sara Mansour", "Mahmoud Nabil", "Yasmin Adel", "Tarek Fawzy", "Amira Soliman",
                "Sherif El-Gamal", "Noha Abdelaziz", "Khaled Metwally", "Mona El-Shazly", "Waleed Zaki",
                "Heba El-Kholy", "Ayman El-Shenawy", "Rasha El-Masry", "Hisham Barakat", "Doaa El-Naggar",
                "Eslam El-Banna", "Samar El-Gendy", "Ashraf El-Kady",
                // 12 Part-Time (S064 - S075)
                "Nadia Farouk", "Hossam Eldin", "Dina Sami", "Wael Shawky", "Ghada Mounir",
                "Magdy Wahba", "Eman Rashad", "Ramy Sobhy", "Soha Labib", "Amr Diab",
                "Injy Kamel", "Bassem Nassar"
        };
        String[] thesisTopics = {
                "Federated Learning for Arabic Medical Imaging",
                "Zero-Trust Intrusion Detection in Smart Grids",
                "Transformer Models for Egyptian Dialect NLP",
                "Formal Verification of Cloud Microservices",
                "Energy-Aware Scheduling for IoT Edge Clusters",
                "Explainable AI for Credit Risk Assessment",
                "Post-Quantum Cryptography on Embedded Devices",
                "Graph Neural Networks for Traffic Prediction",
                "Automated Vulnerability Triage in CI/CD Pipelines",
                "Real-Time Arabic Speech Recognition with Conformers",
                "Differential Privacy in Healthcare Data Lakes",
                "Consensus Optimization for Permissioned Blockchains",
                "Computer Vision for Precision Agriculture in the Nile Delta",
                "Adaptive Load Balancing in Multi-Region Kubernetes",
                "Deep Reinforcement Learning for Warehouse Robotics",
                "Semantic Code Search Using Contrastive Learning",
                "Malware Family Classification via Control-Flow Graphs",
                "Low-Latency Video Analytics on Edge GPUs"
        };

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < fullNames.length; i++) {
                int num = i + 1;
                String id = String.format("S%03d", num);
                String name = fullNames[i];
                String emailLocal = name.toLowerCase().replaceAll("[^a-z]+", ".");
                String email = emailLocal + "." + num + "@eelu.edu.eg";

                String type;
                String thesis = null;
                if (num <= 45) {
                    type = "UNDERGRADUATE";
                } else if (num <= 63) {
                    type = "GRADUATE";
                    thesis = thesisTopics[num - 46];
                } else {
                    type = "PART_TIME";
                }

                stmt.setString(1, id);
                stmt.setString(2, name);
                stmt.setString(3, email);
                stmt.setString(4, type);
                if (thesis == null) {
                    stmt.setNull(5, Types.VARCHAR);
                } else {
                    stmt.setString(5, thesis);
                }
                stmt.executeUpdate();
            }
        }
    }

    private static void seedRichCourses(Connection conn) throws SQLException {
        String sql = "INSERT INTO courses (code, title, credit_hours, capacity, type, lab_hours) VALUES (?, ?, ?, ?, ?, ?)";
        // CS405 has capacity 15 (filled 15/15 by S001-S015) for live Course Full demos.
        Object[][] courses = {
                {"CS101", "Data Structures", 3, 50, "CORE", null},
                {"CS201", "Software Engineering", 3, 50, "CORE", null},
                {"CS205", "Database Systems", 3, 45, "CORE", null},
                {"CS301", "Design & Analysis of Algorithms", 3, 45, "CORE", null},
                {"CS305", "Computer Networks", 3, 45, "CORE", null},
                {"EL210", "Project Management", 2, 45, "ELECTIVE", null},
                {"EL310", "Machine Learning", 3, 40, "ELECTIVE", null},
                {"EL320", "Cloud Computing", 3, 40, "ELECTIVE", null},
                {"EL330", "Cybersecurity Fundamentals", 3, 40, "ELECTIVE", null},
                {"CS405", "UI/UX Engineering Seminar", 2, 15, "ELECTIVE", null},
                {"CS310", "Operating Systems Lab", 3, 40, "LAB", 2},
                {"CS320", "Networks & Security Lab", 3, 40, "LAB", 3},
                {"CS330", "Mobile App Development Lab", 3, 40, "LAB", 2}
        };
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (Object[] row : courses) {
                stmt.setString(1, (String) row[0]);
                stmt.setString(2, (String) row[1]);
                stmt.setInt(3, (Integer) row[2]);
                stmt.setInt(4, (Integer) row[3]);
                stmt.setString(5, (String) row[4]);
                if (row[5] == null) {
                    stmt.setNull(6, Types.INTEGER);
                } else {
                    stmt.setInt(6, (Integer) row[5]);
                }
                stmt.executeUpdate();
            }
        }
    }

    private static void seedRichTimeSlots(Connection conn) throws SQLException {
        String sql = "INSERT INTO time_slots (course_code, day, start_time, end_time) VALUES (?, ?, ?, ?)";
        // CS310 (Sun 10:00-11:30) intentionally overlaps CS101 (Sun 09:00-10:30) and CS205 (Sun 11:00-12:30)
        // for live Timetable Conflict demos; all other course pairs are mutually disjoint.
        String[][] slots = {
                {"CS101", "SUNDAY", "09:00", "10:30"},
                {"CS101", "TUESDAY", "09:00", "10:30"},
                {"CS201", "MONDAY", "10:00", "11:30"},
                {"CS201", "WEDNESDAY", "10:00", "11:30"},
                {"CS205", "SUNDAY", "11:00", "12:30"},
                {"CS205", "TUESDAY", "11:00", "12:30"},
                {"CS301", "MONDAY", "12:00", "13:30"},
                {"CS301", "WEDNESDAY", "12:00", "13:30"},
                {"CS305", "THURSDAY", "09:00", "10:30"},
                {"EL210", "THURSDAY", "11:00", "12:30"},
                {"EL310", "SUNDAY", "13:00", "14:30"},
                {"EL310", "TUESDAY", "13:00", "14:30"},
                {"EL320", "MONDAY", "14:00", "15:30"},
                {"EL330", "THURSDAY", "15:30", "17:00"},
                {"CS405", "WEDNESDAY", "14:00", "15:30"},
                {"CS310", "SUNDAY", "10:00", "11:30"},
                {"CS310", "THURSDAY", "13:00", "15:00"},
                {"CS320", "TUESDAY", "15:00", "17:00"},
                {"CS320", "WEDNESDAY", "16:00", "18:00"},
                {"CS330", "SUNDAY", "15:00", "17:00"},
                {"CS330", "MONDAY", "16:00", "18:00"}
        };
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (String[] row : slots) {
                stmt.setString(1, row[0]);
                stmt.setString(2, row[1]);
                stmt.setString(3, row[2]);
                stmt.setString(4, row[3]);
                stmt.executeUpdate();
            }
        }
    }

    private static void seedRichEnrollmentsAndGrades(Connection conn) throws SQLException {
        String enrollSql = "INSERT INTO enrollments (student_id, course_code) VALUES (?, ?)";
        String gradeSql = "INSERT INTO grades (student_id, course_code, assignments, midterm, final_exam) VALUES (?, ?, ?, ?, ?)";

        // Conflict-free 3-course combos for Undergraduates (S001-S015 fill CS405 to 15/15).
        // None of the combos containing CS310 include CS101 or CS205.
        String[][] ugFullCourseCombos = {
                {"CS101", "CS405", "CS320"},
                {"CS201", "CS405", "CS330"},
                {"CS205", "CS405", "CS320"},
                {"CS301", "CS405", "CS310"},
                {"CS305", "CS405", "CS330"}
        };
        String[][] ugRegularCombos = {
                {"CS101", "EL310", "CS320"},
                {"CS201", "EL320", "CS330"},
                {"CS205", "EL210", "CS320"},
                {"CS301", "EL330", "CS310"},
                {"CS305", "EL310", "CS310"},
                {"CS101", "EL210", "CS330"},
                {"CS201", "EL330", "CS320"}
        };
        String[][] gradCombos = {
                {"CS301", "EL310", "CS310"},
                {"CS305", "EL320", "CS310"},
                {"CS201", "EL330", "CS320"},
                {"CS301", "EL320", "CS330"},
                {"CS305", "EL310", "CS330"},
                {"CS205", "EL330", "CS320"}
        };
        String[][] partTimeCombos = {
                {"CS201", "CS310"}, // 6/6 credits -> ideal for live Credit Limit demo on S064
                {"CS305", "CS320"},
                {"CS101", "EL210"},
                {"CS205", "EL320"},
                {"CS301", "CS330"}
        };

        // Bell-curve score patterns per student tier (assignments, midterm, finalExam):
        // Tiers 0..4 map cleanly across all 5 GPA buckets (<1.0, 1.0-2.0, 2.0-3.0, 3.0-3.5, 3.5-4.0).
        double[][][] tierScores = {
                // Tier 0 (< 1.0): F / F / D -> GPA 0.00 - 0.33
                {{52, 48, 50}, {56, 52, 54}, {63, 61, 62}},
                // Tier 1 (1.0 - 2.0): D / D / C -> GPA 1.00 - 1.50
                {{64, 62, 63}, {66, 65, 64}, {74, 72, 73}},
                // Tier 2 (2.0 - 3.0): C / B / C -> GPA 2.33 - 2.50
                {{75, 73, 74}, {84, 82, 83}, {76, 74, 75}},
                // Tier 3 (3.0 - 3.5): B / B / A -> GPA 3.00 - 3.33
                {{85, 83, 84}, {82, 84, 86}, {92, 91, 93}},
                // Tier 4 (3.5 - 4.0): A / A / A or B -> GPA 3.67 - 4.00
                {{95, 93, 94}, {92, 91, 94}, {91, 92, 93}}
        };

        try (PreparedStatement enrollStmt = conn.prepareStatement(enrollSql);
             PreparedStatement gradeStmt = conn.prepareStatement(gradeSql)) {

            int enrolledStudentIndex = 0;
            for (int num = 1; num <= 75; num++) {
                // Leave 3 students unenrolled (S044, S045, S075) for fresh enrollment / empty-state demos.
                if (num == 44 || num == 45 || num == 75) {
                    continue;
                }

                String studentId = String.format("S%03d", num);
                String[] courses;
                if (num <= 15) {
                    courses = ugFullCourseCombos[(num - 1) % ugFullCourseCombos.length];
                } else if (num <= 43) {
                    courses = ugRegularCombos[(num - 16) % ugRegularCombos.length];
                } else if (num <= 63) {
                    courses = gradCombos[(num - 46) % gradCombos.length];
                } else {
                    courses = partTimeCombos[(num - 64) % partTimeCombos.length];
                }

                // Assign realistic bell-curve GPA tier across the 72 enrolled students:
                // 4 in <1.0, 8 in 1.0-2.0, 18 in 2.0-3.0, 22 in 3.0-3.5, 20 in 3.5-4.0.
                int tier;
                if (enrolledStudentIndex < 4) {
                    tier = 0;
                } else if (enrolledStudentIndex < 12) {
                    tier = 1;
                } else if (enrolledStudentIndex < 30) {
                    tier = 2;
                } else if (enrolledStudentIndex < 52) {
                    tier = 3;
                } else {
                    tier = 4;
                }
                // Rotate tier deterministically by prime stride so S001 starts strong (high GPA)
                // while preserving the exact bell-curve counts (4, 8, 18, 22, 20).
                int permutedIdx = (enrolledStudentIndex * 17 + 55) % 72;
                if (permutedIdx < 4) {
                    tier = 0;
                } else if (permutedIdx < 12) {
                    tier = 1;
                } else if (permutedIdx < 30) {
                    tier = 2;
                } else if (permutedIdx < 52) {
                    tier = 3;
                } else {
                    tier = 4;
                }

                // Leave 12 enrollments Pending (last course for every 6th enrolled student, including S001).
                boolean leaveLastPending = (enrolledStudentIndex % 6 == 0);

                for (int cIdx = 0; cIdx < courses.length; cIdx++) {
                    String courseCode = courses[cIdx];
                    enrollStmt.setString(1, studentId);
                    enrollStmt.setString(2, courseCode);
                    enrollStmt.executeUpdate();

                    boolean isLast = (cIdx == courses.length - 1);
                    if (leaveLastPending && isLast) {
                        continue;
                    }

                    double[] base = tierScores[tier][cIdx % tierScores[tier].length];
                    double jitter = ((num + cIdx) % 3) - 1.0; // -1.0, 0.0, or +1.0 within band
                    gradeStmt.setString(1, studentId);
                    gradeStmt.setString(2, courseCode);
                    gradeStmt.setDouble(3, clampScore(base[0] + jitter));
                    gradeStmt.setDouble(4, clampScore(base[1] + jitter));
                    gradeStmt.setDouble(5, clampScore(base[2] + jitter));
                    gradeStmt.executeUpdate();
                }
                enrolledStudentIndex++;
            }
        }
    }

    private static double clampScore(double score) {
        return Math.max(0.0, Math.min(100.0, score));
    }
}
