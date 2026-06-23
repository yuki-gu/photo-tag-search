package jp.ac.gifu_u.s.yuki;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

// ラベルテーブルのスキーマ
@Entity(tableName = "label", indices = {@Index(value = {"label"}, unique = true)})
public class LabelEntity {
    @PrimaryKey(autoGenerate = true)
    public int id;

    @ColumnInfo(name = "label")
    public String label;

    @ColumnInfo(name = "japanese")
    public String japanese;
}
