package com.example.filtrosimagen;

import android.graphics.*;
import android.os.Bundle;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

public class ImageFilterDemo extends AppCompatActivity {

    private ImageView imageViewOriginal;
    private ImageView imageViewFiltered;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_image_filter_demo);
        imageViewOriginal = findViewById(R.id.imageViewOriginal);
        imageViewFiltered = findViewById(R.id.imageViewFiltered);
        Bitmap originalBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.sample_image);
        imageViewOriginal.setImageBitmap(originalBitmap);
        Bitmap filteredBitmap = applyGrayScaleFilter(originalBitmap);
        imageViewFiltered.setImageBitmap(filteredBitmap);
    }

    private Bitmap applyGrayScaleFilter(Bitmap originalBitmap) {
        Bitmap grayScaleBitmap = Bitmap.createBitmap(originalBitmap.getWidth(),
                originalBitmap.getHeight(), originalBitmap.getConfig());
        Canvas canvas = new Canvas(grayScaleBitmap);
        ColorMatrix colorMatrix = new ColorMatrix();
        colorMatrix.setSaturation(0);
        Paint paint = new Paint();
        paint.setColorFilter(new ColorMatrixColorFilter(colorMatrix));
        canvas.drawBitmap(originalBitmap, 0, 0, paint);
        return grayScaleBitmap;
    }
}
