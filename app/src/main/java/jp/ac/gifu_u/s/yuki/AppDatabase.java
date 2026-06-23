package jp.ac.gifu_u.s.yuki;

import androidx.room.Database;
import androidx.room.RoomDatabase;

// データベースのアクセスポイント
@Database(entities = {ImageFileEntity.class, LabelEntity.class, ImageLabelCrossRef.class},
        version = 7)
public abstract class AppDatabase extends RoomDatabase {
    // 各テーブルへのアクセスポイント
    public abstract ImageFileDao imageFileDao();
    public abstract LabelDao labelDao();
    public abstract ImageLabelCrossRefDao imageLabelCrossRefDao();
}
