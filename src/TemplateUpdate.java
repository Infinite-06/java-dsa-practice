import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.*;

/** Refresh only identified 1.5.1 through 1.5.3 exercise frames. Do not rewrite a learner's methods. */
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
        Map<String,String[]> previous=new HashMap<>();
        for(String line:Engine.resource("frames-152.tsv").lines().toList()){
            String[] fields=line.split("\t");previous.put(fields[0],fields);
        }
        Map<String,String[]> recent=new HashMap<>();
        for(String line:Engine.resource("frames-153.tsv").lines().toList()){
            String[] fields=line.split("\t");recent.put(fields[0],fields);
        }
        Path projects=home.resolve("projects"),backup=null;
        if(!Files.isDirectory(projects,LinkOption.NOFOLLOW_LINKS))return null;
        for(var q:tasks){
            if(!q.program()||q.retired())continue;
            if(q.code().equals("P18-B")&&Files.notExists(projects.resolve(q.code()),LinkOption.NOFOLLOW_LINKS)
                &&tasks.size()==previous.size()+1){
                Path tmp=Files.createTempDirectory(projects,".heap-");
                try{
                    PracticeFiles.blank(tmp,q);
                    Files.move(tmp,projects.resolve(q.code()));
                }finally{if(Files.exists(tmp))PracticeFiles.discard(tmp);}
            }
            if(!previous.containsKey(q.id()))continue;
            if(q.code().equals("P18-A")&&Files.notExists(projects.resolve(q.code()),LinkOption.NOFOLLOW_LINKS)
                &&Files.isDirectory(projects.resolve("P18"),LinkOption.NOFOLLOW_LINKS)){
                Files.move(projects.resolve("P18"),projects.resolve(q.code()));
            }
            Path d=projects.resolve(q.code()),file=d.resolve("Test.java"),input=d.resolve("input.dat");
            if(!Files.isDirectory(d,LinkOption.NOFOLLOW_LINKS)||!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)
                ||!Files.isRegularFile(input,LinkOption.NOFOLLOW_LINKS))continue;
            String old=Files.readString(file),t=q.template();
            Matcher m=MARKERS.matcher(old);
            int start=old.indexOf(HEADER);
            if(!m.find()||start<0||start>=m.start()||m.group(2).contains("**********Begin"))continue;
            String label=q.code().equals("P18-A")&&old.contains("Practice P18 ")?"P18":q.code();
            String frame=(old.substring(start,m.start())+old.substring(m.end()))
                .replace("Practice "+label+" ","Practice "+q.id()+" ")
                .replace("projects/"+label+"\"","projects/"+q.id()+"\"")
                .replace("Open the "+label+" folder","Open the "+q.id()+" folder");
            String[] meta=previous.get(q.id());
            String fingerprint=digest(frame);
            String compact=digest(frame.replaceAll("\\s+"," "));
            String[] newer=recent.get(q.id());
            if(newer!=null&&(newer[1].equals(fingerprint)||newer[3].equals(compact)))meta=newer;
            else if(!meta[1].equals(fingerprint)&&!fingerprint.equals(known.get(q.id()))&&
                    !meta[3].equals(compact))continue;
            var cases=Files.readAllLines(input);
            if(!digest(String.join("\n",cases)).equals(meta[2]) &&
               !(q.id().equals("P06")&&cases.equals(q.cases().subList(0,9))) &&
               !cases.equals(q.cases()))continue;
            String next=old.substring(0,start)+t.substring(t.indexOf(HEADER),t.indexOf(Engine.BEGIN))
                +m.group()+t.substring(t.indexOf(Engine.END)+Engine.END.length());
            try{if(!Engine.extract(old).equals(Engine.extract(next)))continue;}
            catch(IllegalArgumentException malformed){continue;}
            if(backup==null){
                Path backups=Files.createDirectories(home.resolve("backups"));
                if(!Files.isDirectory(backups,LinkOption.NOFOLLOW_LINKS))throw new IOException("请检查备份目录");
                backup=Files.createTempDirectory(backups,"before-1.5.4-");
            }
            Path out=Files.createDirectory(backup.resolve(q.code()));
            Files.copy(file,out.resolve("Test.java"));
            Files.copy(input,out.resolve("input.dat"));
            for(String name:List.of("output.dat","output.check")){
                if(Files.isRegularFile(d.resolve(name),LinkOption.NOFOLLOW_LINKS))Files.copy(d.resolve(name),out.resolve(name));
            }
            if(!old.equals(Files.readString(file))||!cases.equals(Files.readAllLines(input)))
                throw new IOException(q.code()+" 在更新期间被修改，请关闭编辑器并重试。");
            Path launch=d.resolve(".vscode/launch.json");
            if(label.equals("P18")&&Files.isDirectory(launch.getParent(),LinkOption.NOFOLLOW_LINKS)
                   &&Files.isRegularFile(launch,LinkOption.NOFOLLOW_LINKS)){
                Files.copy(launch,out.resolve("launch.json"));
                replace(launch,Files.readString(launch).replace("Run P18\"","Run P18-A\""));
            }
            // Previous results stay available as history. Only a new run can validate the expanded tests.
            replace(input,q.get("input.dat"));
            replace(file,next);
        }
        return backup;
    }
}
