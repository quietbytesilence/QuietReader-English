package app.quietreader;
import android.content.*;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;
public class QuoteProvider extends ContentProvider {
    public boolean onCreate(){return true;}
    private File file(Uri uri)throws FileNotFoundException{
        String name=uri.getLastPathSegment();
        if(name==null||!name.matches("quote_[0-9]+\\.png"))throw new FileNotFoundException();
        File f=new File(new File(getContext().getCacheDir(),"quotes"),name);
        if(!f.isFile())throw new FileNotFoundException();return f;
    }
    public String getType(Uri uri){return "image/png";}
    public Cursor query(Uri uri,String[] projection,String selection,String[] args,String sort){
        try{File f=file(uri);String[] cols=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;
        Object[] values=new Object[cols.length];for(int i=0;i<cols.length;i++)values[i]=cols[i].equals(OpenableColumns.DISPLAY_NAME)?f.getName():cols[i].equals(OpenableColumns.SIZE)?f.length():null;
        MatrixCursor c=new MatrixCursor(cols);c.addRow(values);return c;}catch(Exception e){return null;}
    }
    public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{if(!"r".equals(mode))throw new FileNotFoundException();return ParcelFileDescriptor.open(file(uri),ParcelFileDescriptor.MODE_READ_ONLY);}
    public Uri insert(Uri u,ContentValues v){throw new SecurityException();}
    public int delete(Uri u,String s,String[] a){throw new SecurityException();}
    public int update(Uri u,ContentValues v,String s,String[] a){throw new SecurityException();}
}
