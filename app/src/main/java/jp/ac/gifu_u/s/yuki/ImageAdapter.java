package jp.ac.gifu_u.s.yuki;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Bitmap;
import android.media.ThumbnailUtils;
import android.net.Uri;
import android.util.Size;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

// RecyclerViewのViewとデータを関連付ける
// refer: https://developer.android.com/develop/ui/views/layout/recyclerview?hl=ja
public class ImageAdapter extends RecyclerView.Adapter<ImageAdapter.ViewHolder> {

    // RecyclerViewのItem1つを表すクラス
    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ImageView imageView;
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.imageView);
        }

        public ImageView getImageView() {
            return imageView;
        }
    }

    private final MainActivity mainActivity;
    private List<Uri> images = new ArrayList<>();  // Uriのリストを表示

    public ImageAdapter(MainActivity mainActivity) {
        this.mainActivity = mainActivity;
    }

    // 新たなUriリストを表示
    @SuppressLint("NotifyDataSetChanged")
    public void setImages(List<Uri> images) {
        this.images = images;
        this.notifyDataSetChanged();  // 内容を変更したことを通知
    }

    // ItemのViewを作成
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.image_recycler_item, parent, false);

        return new ViewHolder(view);
    }

    // Itemの内容を設定
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Uri uri = images.get(position);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            // 画像のサムネイルを作成
            int size = mainActivity.recyclerView.getWidth() / 4;
            Bitmap thumbnail = null;
            try {
                thumbnail = mainActivity.resolver.loadThumbnail(uri, new Size(size, size), null);  // 縮小画像を取得
                thumbnail = ThumbnailUtils.extractThumbnail(thumbnail, size, size);  // CenterCrop
            } catch (IOException e) {
                e.printStackTrace();
            }
            holder.getImageView().setImageBitmap(thumbnail);  // Viewにbitmapを設定
        }

        // 画像クリック時に外部ビューアを呼び出す
        holder.getImageView().setOnClickListener(view -> {
            // refer: https://developer.android.com/guide/components/intents-filters?hl=ja#Building
            Intent intent = new Intent();
            intent.setAction(Intent.ACTION_VIEW);  // 外部アプリでデータを表示
            intent.setDataAndType(uri, "image/*");  // 画像のMIMEタイプを指定
            mainActivity.startActivity(intent);  // 実行
        });
    }

    // Itemの総数
    @Override
    public int getItemCount() {
        return images.size();
    }
}
