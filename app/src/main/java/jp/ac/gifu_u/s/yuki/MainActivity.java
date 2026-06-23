package jp.ac.gifu_u.s.yuki;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.room.Room;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.reactivex.Completable;
import io.reactivex.Observable;
import io.reactivex.Single;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;

public class MainActivity extends AppCompatActivity implements View.OnClickListener{

    SharedPreferences sharedPref;  // Key-Value
    private static final String MEDIA_GENERATION_KEY = "media_generation";  // generation保存用のKey
    private static final String MEDIA_VERSION_KEY = "media_version";  // version保存用のkey

    // 各Viewのインスタンス
    private CustomAutoCompleteTextView labelInput;
    private Button findButton;
    public RecyclerView recyclerView;
    private ImageAdapter imageAdapter;

    private AppDatabase db;  // データベースアクセス用

    public ContentResolver resolver;
    private Disposable labelImagesDisposable = null;  // ラベル付け処理のリソース開放用戻り値
    private Disposable labelGetAllDisposable = null;  // ラベル入力候補設定のラベル取得処理のリソース開放用戻り値
    private Disposable searchImagesDisposable = null;  // 画像検索のリソース開放用戻り値


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Key-Valueデータから過去のMediaストレージのバージョン値を取得
        // refer: https://developer.android.com/training/data-storage/shared-preferences?hl=ja
        sharedPref = getPreferences(MODE_PRIVATE);
        String oldMediaVersion = sharedPref.getString(MEDIA_VERSION_KEY, null);
        long oldMediaGeneration = sharedPref.getLong(MEDIA_GENERATION_KEY, -1);

        // ContentResolverを保存
        resolver = getApplicationContext().getContentResolver();

        // 各Viewのインスタンスを取得
        labelInput = findViewById(R.id.label_input);
        findButton = findViewById(R.id.find_button);
        recyclerView = findViewById(R.id.recycler_view);

        // テキストボックスクリック時にドロップダウンリストを表示
        labelInput.setOnClickListener(view -> labelInput.showDropDown());

        // recyclerViewの表示設定
        recyclerView.setLayoutManager(new GridLayoutManager(this, 4));  // 横4列のグリッド
        imageAdapter = new ImageAdapter(this);  // カスタムアダプタを設定
        recyclerView.setAdapter(imageAdapter);

        // ラベル一覧を含む事前パッケージ化済みデータベースをインポート
        // refer: https://developer.android.com/training/data-storage/room/prepopulate?hl=ja
        db = Room.databaseBuilder(getApplicationContext(), AppDatabase.class, "image-label.db")
                .createFromAsset("database/image-label.db")  // assetsフォルダ内に配置
                .fallbackToDestructiveMigration()
                .build();

        // ラベル入力候補を設定
        labelGetAllDisposable = getLabels().observeOn(AndroidSchedulers.mainThread()).subscribe(
                labels -> {
                    // AutoCompleteTextViewの入力候補の内容を設定
                    // リストからアダプタを作成
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, labels);
                    labelInput.setAdapter(adapter);
                },
                error -> {
                    // エラー発生時
                    System.err.println(error);
                }
        );


        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // 現在のMediaストレージのバージョン値を取得
            String newMediaVersion = MediaStore.getVersion(this, MediaStore.VOLUME_EXTERNAL);
            long newMediaGeneration = MediaStore.getGeneration(this, MediaStore.VOLUME_EXTERNAL);

            // Mediaストレージが更新されていたら画像を再読み込み(ラベル付け)
            if (!newMediaVersion.equals(oldMediaVersion) || oldMediaGeneration < newMediaGeneration) {
                // 新しいバージョン値を保存
                SharedPreferences.Editor editor = sharedPref.edit();
                editor.putString(MEDIA_VERSION_KEY, newMediaVersion);
                editor.putLong(MEDIA_GENERATION_KEY, newMediaGeneration);

                // 読み込み中はボタンを無効にする
                findButton.setText("画像を読み込み中");
                findButton.setEnabled(false);

                labelImages(editor);  // ラベル付け
            }
        }
    }

    // データベースの新規作成(/data/data/[app]/databases/[データベース名] にファイルが格納される)
    // スキーマ変更時はAppDatabaseのバージョンを上げた後に実行
    public void createNewDatabase() {
        // データベースを新規作成
        db = Room.databaseBuilder(getApplicationContext(),
                AppDatabase.class, "image-label.db").fallbackToDestructiveMigration().build();

        // ラベルを挿入
        LabelEntity entity = new LabelEntity();
        entity.label = "TestLabel";
        Disposable disposable = db.labelDao().insertAll(entity)
                .subscribeOn(Schedulers.io())
                .retry(1)
                .subscribe(
                        () -> {
                            System.out.println("Success!");
                        },
                        error -> {
                            System.err.println(error);
                        }
                );
    }

    @Override
    public void onClick(View v) {
        String label = labelInput.getText().toString();  // 入力ラベルを取得
        List<String> labels = Collections.singletonList(label);
        searchImages(labels);  // 検索して結果を表示
    }

    @Override
    protected void onStart() {
        super.onStart();
    }

    @Override
    // 一時停止状態が解除されたとき(他のアプリから戻ったとき)
    protected void onResume() {
        super.onResume();
        // 保存データの読み込み処理
    }

    @Override
    // 一時停止状態になった時(アプリ切り替え時)
    protected void onPause() {
        super.onPause();
        // 保存処理
    }

    @Override
    // 休止状態になった時(バックグラウンド)
    protected void onStop() {
        super.onStop();
    }

    @Override
    // アプリ終了時
    protected void onDestroy() {
        super.onDestroy();
        // リソースを解放
        if (labelImagesDisposable != null && !labelImagesDisposable.isDisposed()) labelImagesDisposable.dispose();
        if (labelGetAllDisposable != null && !labelGetAllDisposable.isDisposed()) labelGetAllDisposable.dispose();
        if (searchImagesDisposable != null && !searchImagesDisposable.isDisposed()) searchImagesDisposable.dispose();
    }


    // 端末内の画像にラベル付け->DBに保存
    // refer: https://reactivex.io/documentation/operators.html
    protected void labelImages(SharedPreferences.Editor editor) {
        Observable<Object> mainTask = getImageUris()  // 端末内から画像を取得
                .flatMap(image -> Observable.combineLatest(  // 画像ラベルをDBに保存
                        Observable.concat(  // 画像情報をDBに保存
                                insertImageToDB(image).toObservable(),  // 画像をDBに保存
                                getIdFromImage(image.uri).toObservable()  // 画像IDを取得
                        ),
                        getLabelsFromImage(Uri.parse(image.uri))  // ラベル付け
                                .flatMap(label -> getIdFromLabel(label).toObservable()),  // ラベルIDを取得
                        (imageID, labelID) -> saveImageLabelCrossRefToDB(imageID, labelID)  // 画像ID&ラベルIDをDBに保存
                )).flatMap(completable -> completable.toObservable());// 保存を実行

        labelImagesDisposable = Observable.concat(
                deleteAllFromDB().toObservable(),  // テーブルの値を全削除
                mainTask
        ).observeOn(AndroidSchedulers.mainThread()).subscribe(
                result -> {},  // 戻り値は無し
                error -> {
                    // エラー発生時
                    System.err.println(error);
                },
                () -> {  // 正常終了時
                    // 完了したことを通知
                    Toast.makeText(this, "画像読み込み終了", Toast.LENGTH_LONG).show();

                    // 検索ボタンを有効化
                    findButton.setText("検索");
                    findButton.setEnabled(true);

                    // 新しいメディアバージョン値を保存
                    editor.apply();
                }
        );
    }

    // 端末内の画像のURIを取得する
    // refer: https://developer.android.com/training/data-storage/shared/media?hl=ja
    protected Observable<ImageFileEntity> getImageUris() {
        Uri uri;  // 検索対象: 画像
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            uri = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL);
        } else {
            uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        }

        // 取得するデータ
        String[] columns = new String[] {
                MediaStore.Images.Media._ID
        };

        // Cursorを取得する
        Single<Cursor> singleCursor = Single.create(emitter -> {
            try {
                // 共有ストレージ内の画像を検索
                Cursor cursor = resolver.query(
                        uri,
                        columns,
                        null,  // 全ての行を選択(WHEREを指定しない)
                        null,  // selectionに文字列を埋め込まない
                        null  // デフォルトのソート順(ORDER BYを指定しない)
                );

                emitter.onSuccess(cursor);
            } catch (Exception e) {
                emitter.onError(e);
            }
        });

        // Cursorから各画像のUriを取得
        Observable<ImageFileEntity> observableImage = singleCursor.toObservable().flatMap(cursor -> Observable.create(emitter -> {
            int idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID);

            // 検索結果の画像を処理
            while (cursor.moveToNext()) {
                long id = cursor.getLong(idColumn);

                // Uriを取得
                Uri contentUri = ContentUris.withAppendedId(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id);

                // ImageFileEntityでUriをWrap
                ImageFileEntity imageEntity = new ImageFileEntity();
                imageEntity.uri = contentUri.toString();
                emitter.onNext(imageEntity);  // ImageFileEntityを返す
            }
            emitter.onComplete();  // 処理完了
        }));

        return observableImage.subscribeOn(Schedulers.io());
    }

    // 画像にラベルを付ける
    // refer: https://developers.google.com/ml-kit/vision/image-labeling/android#java
    protected Observable<String> getLabelsFromImage(Uri imageUri) {
        Observable<ImageLabel> observableImageLabel = Observable.create(emitter -> {
            // 入力用のInputImageを作成
            InputImage image;
            try {
                image = InputImage.fromFilePath(this, imageUri);
            } catch (IOException e) {
                emitter.onError(e);
                return;
            }

            // 画像のラベリング
            ImageLabeler labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS);
            labeler.process(image)
                    .addOnSuccessListener(labels -> {
                        // ラベリング終了時
                        for (ImageLabel label : labels) {
                            emitter.onNext(label);  // 各ラベルを出力
                        }
                        emitter.onComplete();  // 処理完了
                    })
                    .addOnFailureListener(emitter::onError);  // エラー発生時
        });

        Observable<String> observableLabel = observableImageLabel
                .filter(imageLabel -> imageLabel.getConfidence() >= 0.5)  // 信頼度が50%以上のラベルを利用
                .map(ImageLabel::getText);  // ラベルの文字列を取得

        return observableLabel.subscribeOn(Schedulers.computation());
    }

    // 画像UriからIDを取得
    protected Single<Integer> getIdFromImage(String uri) {
        return db.imageFileDao().findByUri(uri)
                .subscribeOn(Schedulers.io())
                .retry(1)
                .map(entity -> entity.id);  // IDを取得
    }

    // ラベル文字列からIDを取得
    protected Single<Integer> getIdFromLabel(String label) {
        return db.labelDao().findByLabel(label)
                .subscribeOn(Schedulers.io())
                .retry(1)
                .map(entity -> entity.id);  // IDを取得
    }

    // 補完候補に表示する全てのラベル文字列を取得
    protected Single<List<String>> getLabels() {
        return db.labelDao().getAll()
                .flatMap(entities -> Observable.fromIterable(entities)
                        .map(entity -> entity.label + " ( " + entity.japanese + " )").toList())  // 表示文字列を作成
                .subscribeOn(Schedulers.io())
                .retry(1);
    }

    // データベースにImageFileEntityを挿入
    protected Completable insertImageToDB(ImageFileEntity image) {
        return db.imageFileDao().insertAll(image)
                .subscribeOn(Schedulers.io()).retry(1);
    }

    // 画像とラベルの関係を保存
    protected Completable saveImageLabelCrossRefToDB(int imageID, int labelID) {
        // レコード作成
        ImageLabelCrossRef entity = new ImageLabelCrossRef();
        entity.imageId = imageID;
        entity.labelId = labelID;

        // 保存
        return db.imageLabelCrossRefDao().insertAll(entity)
                .subscribeOn(Schedulers.io()).retry(1);
    }

    // imageFileとimageLabelCrossRefのテーブルを空にする
    protected Completable deleteAllFromDB() {
        return Completable.mergeArray(
                db.imageFileDao().deleteAll().subscribeOn(Schedulers.io()).retry(1),
                db.imageLabelCrossRefDao().deleteAll().subscribeOn(Schedulers.io()).retry(1)
        );
    }

    // ラベルから画像を検索
    protected void searchImages(List<String> labels) {
        if (searchImagesDisposable != null && !searchImagesDisposable.isDisposed()) searchImagesDisposable.dispose();
        searchImagesDisposable = db.imageLabelCrossRefDao().getImagesFromLabel(labels)
                .subscribeOn(Schedulers.io()).retry(1).observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                        images -> {
                            // 検索結果
                            List<Uri> uris = new ArrayList<>();
                            for (ImageFileEntity image : images) {
                                uris.add(Uri.parse(image.uri));  // Uriを取得
                            }
                            imageAdapter.setImages(uris);  // 画像を表示
                        },
                        error -> {
                            System.err.println(error);
                        }
                );
    }
}