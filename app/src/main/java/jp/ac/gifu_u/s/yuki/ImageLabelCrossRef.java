package jp.ac.gifu_u.s.yuki;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

// 画像ファイルとラベルの関係を表すテーブル
@Entity(tableName = "images_labels", primaryKeys = {"image_id", "label_id"}, indices = {@Index(value = {"label_id"})}, foreignKeys = {
        // 外部キー制約
        @ForeignKey(entity = ImageFileEntity.class, parentColumns = "id", childColumns = "image_id", onDelete = ForeignKey.CASCADE),
        @ForeignKey(entity = LabelEntity.class, parentColumns = "id", childColumns = "label_id", onDelete = ForeignKey.CASCADE)
        })
public class ImageLabelCrossRef {
    @ColumnInfo(name = "image_id")
    public int imageId;

    @ColumnInfo(name = "label_id")
    public int labelId;
}
