import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.*;

/** Refresh only identified 1.5.1 exercise frames. Do not rewrite a learner's methods. */
final class TemplateUpdate {
    private static final Pattern MARKERS=Pattern.compile("(/\\*{10}\\h*Begin\\h*\\*{10}/)(.*?)(/\\*{10}\\h*End\\h*\\*{10}/)",Pattern.DOTALL);
    private static final String HEADER="/*----";
    private static String digest(String frame) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
            .digest(frame.replace("\r\n","\n").getBytes(StandardCharsets.UTF_8)));
    }
    private static void replace(Path dest,String text)throws IOException{
        Path tmp=Files.createTempFile(dest.getParent(),".refresh-",".tmp");
        try{
            Files.writeString(tmp,text);
            try{Files.move(tmp,dest,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(tmp,dest,StandardCopyOption.REPLACE_EXISTING);}
        }finally{Files.deleteIfExists(tmp);}
    }
    static Path refresh(Path home,List<Engine.Task> tasks)throws Exception{
        Map<String,String> known=new HashMap<>();
        for(String line:Engine.resource("frames-151.tsv").lines().toList()){
            String[] pair=line.split("\t");known.put(pair[0],pair[1]);
        }
        Path projects=home.resolve("projects"),backup=null;
        if(!Files.isDirectory(projects,LinkOption.NOFOLLOW_LINKS))return null;
        for(var q:tasks){
            if(!q.program()||q.retired()||!known.containsKey(q.id()))continue;
            Path d=projects.resolve(q.code()),file=d.resolve("Test.java"),input=d.resolve("input.dat");
            if(!Files.isDirectory(d,LinkOption.NOFOLLOW_LINKS)||!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)
                ||!Files.isRegularFile(input,LinkOption.NOFOLLOW_LINKS))continue;
            String old=Files.readString(file),t=q.template();
            Matcher m=MARKERS.matcher(old);
            int start=old.indexOf(HEADER);
            if(!m.find()||start<0||start>=m.start()||m.group(2).contains("**********Begin"))continue;
            String frame=(old.substring(start,m.start())+old.substring(m.end()))
                .replace("Practice "+q.code()+" ","Practice "+q.id()+" ")
                .replace("projects/"+q.code()+"\"","projects/"+q.id()+"\"")
                .replace("Open the "+q.code()+" folder","Open the "+q.id()+" folder");
            if(!known.get(q.id()).equals(digest(frame)))continue;
            var cases=Files.readAllLines(input);
            boolean extra=q.id().equals("P06")&&cases.equals(q.cases().subList(0,9));
            if(!extra&&!cases.equals(q.cases()))continue;
            String next=old.substring(0,start)+t.substring(t.indexOf(HEADER),t.indexOf(Engine.BEGIN))
                +m.group()+t.substring(t.indexOf(Engine.END)+Engine.END.length());
            try{if(!Engine.extract(old).equals(Engine.extract(next)))continue;}
            catch(IllegalArgumentException malformed){continue;}
            if(backup==null){
                Path backups=Files.createDirectories(home.resolve("backups"));
                if(!Files.isDirectory(backups,LinkOption.NOFOLLOW_LINKS))throw new IOException("请检查备份目录");
                backup=Files.createTempDirectory(backups,"before-1.5.2-");
            }
            Path out=Files.createDirectory(backup.resolve(q.code()));
            Files.copy(file,out.resolve("Test.java"));
            if(extra)Files.copy(input,out.resolve("input.dat"));
            if(!old.equals(Files.readString(file))||!cases.equals(Files.readAllLines(input)))
                throw new IOException(q.code()+" 在更新期间被修改，请关闭编辑器并重试。");
            // A banner-only change does not invalidate a previously verified program run.
            Path check=d.resolve("output.check"),record=home.resolve("progress.properties");
            boolean bannerOnly=!extra&&!q.id().equals("P06")&&old.substring(m.start()).replace("\r\n","\n")
                    .equals(next.substring(start+t.indexOf(Engine.BEGIN)-t.indexOf(HEADER)).replace("\r\n","\n"));
            String stamp=null;
            if(bannerOnly&&Files.isRegularFile(check,LinkOption.NOFOLLOW_LINKS)&&Files.isRegularFile(d.resolve("output.dat"),LinkOption.NOFOLLOW_LINKS)){
                String previous=Files.readString(check).strip();
                if(previous.equals(Engine.stamp(d))){
                    Files.copy(check,out.resolve("output.check"));
                    stamp=previous;
                }
            }
            // Updating input first makes a retry safe even after an interrupted upgrade.
            if(extra)replace(input,q.get("input.dat"));
            replace(file,next);
            if(stamp!=null&&next.equals(Files.readString(file))){
                String updated=Engine.stamp(d);
                if(!stamp.substring(stamp.indexOf(' ')).equals(updated.substring(updated.indexOf(' '))))continue;
                replace(check,updated);
                if(Files.isRegularFile(record,LinkOption.NOFOLLOW_LINKS)){
                    Properties props=new Properties();
                    try(var in=Files.newInputStream(record)){props.load(in);}
                    if(stamp.equals(props.getProperty(q.id()+".stamp"))){
                        Path last=backup.resolve("progress.properties");
                        if(Files.notExists(last))Files.copy(record,last);
                        props.setProperty(q.id()+".stamp",updated);
                        PracticeFiles.store(record,props);
                    }
                }
            }
        }
        return backup;
    }
}
