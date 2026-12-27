package com.meadow.moomeadow;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;

/** Minimal read-only content provider so APK installs work on Android 7+ without FileUriExposedException. */
public class LocalApkProvider extends ContentProvider {
    public static Uri apkUri(android.content.Context context) {
        return Uri.parse("content://" + context.getPackageName() + ".files/update.apk");
    }

    @Override public boolean onCreate() { return true; }

    private boolean valid(Uri uri) {
        return uri != null && uri.getPathSegments().size() == 1 && "update.apk".equals(uri.getPathSegments().get(0));
    }

    @Override public String getType(Uri uri) {
        return valid(uri) ? "application/vnd.android.package-archive" : null;
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sortOrder) {
        if (!valid(uri) || getContext() == null) return null;
        File f = new File(getContext().getCacheDir(), "update.apk");
        String[] cols = projection == null ? new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE} : projection;
        MatrixCursor cursor = new MatrixCursor(cols);
        Object[] row = new Object[cols.length];
        for (int i = 0; i < cols.length; i++) {
            if (OpenableColumns.DISPLAY_NAME.equals(cols[i])) row[i] = "MooMeadow-debug.apk";
            else if (OpenableColumns.SIZE.equals(cols[i])) row[i] = f.isFile() ? f.length() : 0L;
        }
        cursor.addRow(row);
        return cursor;
    }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!valid(uri) || mode == null || !"r".equals(mode) || getContext() == null) {
            throw new FileNotFoundException("Only read access to the verified update APK is supported");
        }
        File f = new File(getContext().getCacheDir(), "update.apk");
        if (!f.isFile()) throw new FileNotFoundException("APK not ready");
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public AssetFileDescriptor openAssetFile(Uri uri, String mode) throws FileNotFoundException {
        File f = getContext() == null ? null : new File(getContext().getCacheDir(), "update.apk");
        return new AssetFileDescriptor(openFile(uri, mode), 0, f != null && f.isFile() ? f.length() : -1L);
    }

    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
