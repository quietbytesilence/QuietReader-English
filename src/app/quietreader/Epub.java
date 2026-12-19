package app.quietreader;

import org.json.*;
import org.w3c.dom.*;
import javax.xml.parsers.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.net.URLDecoder;
import java.util.*;
import java.util.zip.*;

final class Epub {
    static final long MAX_FILE=150L*1024*1024, MAX_ENTRY=30L*1024*1024;
    final File file;
    final JSONObject meta;
    final String id;
    Epub(File file,String id,String filename) throws Exception {
        this.file=file; this.id=id;
        try(ZipFile z=new ZipFile(file)) {
            if (z.size()>12000) throw new IOException("The EPUB contains too many files.");
            if (z.getEntry("META-INF/container.xml")==null) throw new IOException("This file is not a valid EPUB.");
            Document container=xml(z,"META-INF/container.xml"); Element root=first(container,"rootfile");
            if(root==null) throw new IOException("EPUB package document missing.");
            String opf=normalize("",root.getAttribute("full-path"));
            Document pkg=xml(z,opf);
            String title=content(first(pkg,"title")),author=content(first(pkg,"creator"));
            if(title.isEmpty()) title=filename.replaceFirst("(?i)\\.epub$","");
            if(author.isEmpty()) author="Unknown author";
            Map<String,String> paths=new HashMap<>(), types=new HashMap<>();
            String cover="",nav="",ncx="";
            for(Element e:all(pkg,"item")) {
                String path=normalize(opf,e.getAttribute("href"));
                if(path.isEmpty()) continue;
                String item=e.getAttribute("id"),type=e.getAttribute("media-type"),props=e.getAttribute("properties");
                paths.put(item,path);types.put(item,type);
                if(props.contains("cover-image")) cover=path;
                if(Arrays.asList(props.split("\\s+")).contains("nav")) nav=path;
                if("application/x-dtbncx+xml".equals(type))ncx=path;
            }
            if(cover.isEmpty()) for(Element e:all(pkg,"meta")) if("cover".equals(e.getAttribute("name"))) cover=paths.getOrDefault(e.getAttribute("content"),"");
            if(cover.isEmpty()) for(String key:paths.keySet()) if(key.toLowerCase(Locale.ROOT).contains("cover")&&types.getOrDefault(key,"").startsWith("image/")){cover=paths.get(key);break;}
            JSONArray spine=new JSONArray();
            for(Element e:all(pkg,"itemref")) {
                String ref=e.getAttribute("idref"),path=paths.get(ref);
                if(path!=null&&z.getEntry(path)!=null&&("application/xhtml+xml".equals(types.get(ref))||"text/html".equals(types.get(ref)))) {
                    spine.put(new JSONObject().put("path",path).put("title","Section "+(spine.length()+1)).put("weight",Math.max(1,z.getEntry(path).getSize())));
                }
            }
            if(spine.length()==0)throw new IOException("No readable text sections found in the EPUB.");
            JSONArray toc=new JSONArray();
            if(!nav.isEmpty()) try{
                Document doc=xml(z,nav); Element tocNav=null;
                for(Element e:all(doc,"nav")) if(e.getAttribute("epub:type").contains("toc")||e.getAttribute("type").contains("toc")||e.getAttribute("role").contains("doc-toc")) {tocNav=e;break;}
                if(tocNav==null)tocNav=first(doc,"nav");
                if(tocNav!=null)for(Element a:all(tocNav,"a")) addToc(toc,spine,nav,a.getAttribute("href"),content(a));
            }catch(Exception ignored){}
            if(toc.length()==0&&!ncx.isEmpty())try{
                Document doc=xml(z,ncx);
                for(Element p:all(doc,"navPoint")) {
                    Element label=direct(p,"navLabel"),c=direct(p,"content");
                    if(label!=null&&c!=null)addToc(toc,spine,ncx,c.getAttribute("src"),content(label));
                }
            }catch(Exception ignored){}
            if(toc.length()==0)for(int i=0;i<spine.length();i++)toc.put(new JSONObject().put("chapter",i).put("title",spine.getJSONObject(i).getString("title")).put("fragment",""));
            if(z.getEntry("META-INF/encryption.xml")!=null) {
                try {
                    Document enc=xml(z,"META-INF/encryption.xml");
                    for(Element e:all(enc,"EncryptionMethod")) {
                        String algorithm=e.getAttribute("Algorithm").toLowerCase(Locale.ROOT);
                        if(!algorithm.contains("embedding")&&!algorithm.contains("obfuscation")&&!algorithm.contains("adobe"))throw new IOException("DRM-protected EPUBs are not supported.");
                    }
                }catch(IOException e){throw e;}catch(Exception ignored){}
            }
            meta=new JSONObject().put("id",id).put("title",title).put("author",author).put("filename",filename).put("cover",cover).put("chapters",spine).put("toc",toc).put("size",file.length()).put("added",System.currentTimeMillis());
        }
    }
    static void addToc(JSONArray toc,JSONArray spine,String base,String href,String title)throws Exception {
        if(title.isEmpty())return;
        String path=normalize(base,href),fragment="";
        int h=href.indexOf('#'); if(h>=0)fragment=decode(href.substring(h+1));
        for(int i=0;i<spine.length();i++) {
            JSONObject c=spine.getJSONObject(i);
            if(c.getString("path").equals(path)){
                if(c.getString("title").startsWith("Section "))c.put("title",title);
                toc.put(new JSONObject().put("chapter",i).put("title",title).put("fragment",fragment));return;
            }
        }
    }
    static String decode(String s){try{return URLDecoder.decode(s.replace("+","%2B"),"UTF-8");}catch(Exception e){return s;}}
    static String normalize(String base,String href){
        if(href==null)return "";
        href=href.split("[?#]",2)[0];
        if(href.isEmpty())return base;
        if(href.matches("(?i)^[a-z][a-z0-9+.-]*:.*")||href.startsWith("//"))return "";
        href=decode(href);
        String parent=base.contains("/")?base.substring(0,base.lastIndexOf('/')+1):"";
        String s=href.startsWith("/")?href.substring(1):parent+href;
        Deque<String> parts=new ArrayDeque<>();
        for(String p:s.split("/")){if(p.isEmpty()||p.equals("."))continue;if(p.equals("..")){if(parts.isEmpty())return "";parts.removeLast();}else parts.addLast(p);}
        return String.join("/",parts);
    }
    static byte[] bytes(ZipFile z,String path,long max)throws IOException{
        ZipEntry e=z.getEntry(path);if(e==null||e.isDirectory())throw new FileNotFoundException(path);
        if(e.getSize()>max)throw new IOException("Resource is too large.");
        try(InputStream in=z.getInputStream(e);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            copy(in,out,max);return out.toByteArray();
        }
    }
    static long copy(InputStream in,OutputStream out,long max)throws IOException{
        byte[] b=new byte[32768];long total=0;int n;while((n=in.read(b))!=-1){total+=n;if(total>max)throw new IOException("Size limit exceeded.");out.write(b,0,n);}return total;
    }
    static Document xml(ZipFile z,String path)throws Exception{
        DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();f.setNamespaceAware(true);f.setExpandEntityReferences(false);
        for(String feature:new String[]{"http://apache.org/xml/features/disallow-doctype-decl","http://xml.org/sax/features/external-general-entities","http://xml.org/sax/features/external-parameter-entities","http://apache.org/xml/features/nonvalidating/load-external-dtd"})try{f.setFeature(feature,false);}catch(Exception ignored){}
        try{f.setFeature(javax.xml.XMLConstants.FEATURE_SECURE_PROCESSING,true);}catch(Exception ignored){}
        try{f.setAttribute("http://javax.xml.XMLConstants/property/accessExternalDTD","");f.setAttribute("http://javax.xml.XMLConstants/property/accessExternalSchema","");}catch(Exception ignored){}
        DocumentBuilder builder=f.newDocumentBuilder();builder.setEntityResolver((p,s)->new org.xml.sax.InputSource(new StringReader("")));
        return builder.parse(new ByteArrayInputStream(bytes(z,path,MAX_ENTRY)));
    }
    static List<Element> all(Node n,String local){List<Element> list=new ArrayList<>();walk(n,local,list);return list;}
    static void walk(Node n,String local,List<Element> list){if(n instanceof Element&&(local.equals(n.getLocalName())||local.equals(n.getNodeName())))list.add((Element)n);for(Node c=n.getFirstChild();c!=null;c=c.getNextSibling())walk(c,local,list);}
    static Element first(Node n,String local){List<Element> a=all(n,local);return a.isEmpty()?null:a.get(0);}
    static Element direct(Node n,String local){for(Node c=n.getFirstChild();c!=null;c=c.getNextSibling())if(c instanceof Element&&(local.equals(c.getLocalName())||local.equals(c.getNodeName())))return (Element)c;return null;}
    static String content(Node n){return n==null?"":n.getTextContent().trim().replaceAll("\\s+"," ");}
    String chapter(int i)throws Exception{
        String path=meta.getJSONArray("chapters").getJSONObject(i).getString("path");
        try(ZipFile z=new ZipFile(file)){byte[] raw=bytes(z,path,12*1024*1024);return new String(raw,StandardCharsets.UTF_8);}
    }
}
