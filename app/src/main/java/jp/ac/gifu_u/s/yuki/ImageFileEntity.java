package jp.ac.gifu_u.s.yuki;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

// 画像ファイルテーブルのスキーマ
@Entity(tableName = "image_file")
public class ImageFileEntity {
    @PrimaryKey(autoGenerate = true)
    public int id;

    @ColumnInfo(name = "uri")
    public String uri;
}
