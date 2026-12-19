package app.quietreader;
import java.io.File;
import org.json.*;
public class EpubTest {
 public static void main(String[] args)throws Exception{
   Epub epub=new Epub(new File(args[0]),"test","fixture.epub");
   if(!epub.meta.getString("title").equals("Paper and Silence"))throw new AssertionError("title");
   if(epub.meta.getJSONArray("chapters").length()!=2)throw new AssertionError("spine");
   if(!epub.meta.getJSONArray("toc").getJSONObject(1).getString("fragment").equals("window"))throw new AssertionError("TOC fragment");
   if(!epub.chapter(0).contains("Paragraph 71"))throw new AssertionError("chapter content");
   if(!epub.chapter(1).contains("café"))throw new AssertionError("UTF-8");
   if(!Epub.normalize("OEBPS/Text/a.xhtml","../Images/a%20b.jpg").equals("OEBPS/Images/a b.jpg"))throw new AssertionError("relative path");
   if(!Epub.normalize("OEBPS/a.xhtml","../../../evil").isEmpty())throw new AssertionError("path safety");
   if(!Epub.normalize("OEBPS/a.xhtml","https://example.com/a").isEmpty())throw new AssertionError("external path");
   System.out.println("PASS metadata, spine, TOC, chapter text, UTF-8 and path normalization.");
   System.out.println(epub.meta);
 }
}
