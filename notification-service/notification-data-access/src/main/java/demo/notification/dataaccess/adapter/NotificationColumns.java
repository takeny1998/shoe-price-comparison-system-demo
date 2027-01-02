package demo.notification.dataaccess.adapter;

import java.sql.ResultSet;
import java.sql.SQLException;

final class NotificationColumns {
    private NotificationColumns() {}

    static String text(ResultSet row, String column) throws SQLException {
        String value = row.getString(column);
        if (value == null) {
            throw new SQLException("알림 저장소의 필수 열이 비어 있습니다. " + column);
        }

        return value;
    }
}
