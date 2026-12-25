import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.*;

/** Update recognized project templates. Back up attempts before changing their frames. */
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
    static boolean weightedGraph(Path file)throws IOException{
        if(!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS))return false;
        String source=Files.readString(file);
        int end=source.indexOf("class Exam");
        return end>0&&source.substring(0,end).contains("Map<Vertex, Map<Vertex, Integer>> buildGraph(");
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
        Map<String,String[]> last=new HashMap<>();
        for(String line:Engine.resource("frames-156.tsv").lines().toList()){
            String[] fields=line.split("\t");last.put(fields[0],fields);
        }
        Map<String,String[]> v157=new HashMap<>();
        for(String line:Engine.resource("frames-157.tsv").lines().toList()){
            String[] fields=line.split("\t");v157.put(fields[0],fields);
        }
        // The old P24/P25 frames supplied both subtree helpers outside the answer.
        for(String line:Engine.resource("frames-158.tsv").lines().toList()){
            String[] fields=line.split("\t");last.put(fields[0],fields);
        }
        // P27 and P30 previously took an integer array.
        for(String line:Engine.resource("frames-160.tsv").lines().toList()){
            String[] fields=line.split("\t");last.put(fields[0],fields);
        }
        // Match the 1.6.1 graph templates separately from earlier versions.
        Map<String,String[]> v161=new HashMap<>();
        for(String line:Engine.resource("frames-161.tsv").lines().toList()){
            String[] fields=line.split("\t");v161.put(fields[0],fields);
        }
        boolean practice=tasks.size()==Engine.tasks(true).size();
        Path projects=home.resolve("projects"),backup=null;
        if(!Files.isDirectory(projects,LinkOption.NOFOLLOW_LINKS))return null;
        for(var q:tasks){
            if(!q.program()||q.retired())continue;
            if(practice&&Set.of("P06-B","P10-B","P15-B","P18-B","P27-B","P42-C","P44").contains(q.code())&&
                Files.notExists(projects.resolve(q.code()),LinkOption.NOFOLLOW_LINKS)){
                Path tmp=Files.createTempDirectory(projects,".variant-");
                try{
                    PracticeFiles.blank(tmp,q);
                    Files.move(tmp,projects.resolve(q.code()));
                }finally{if(Files.exists(tmp))PracticeFiles.discard(tmp);}
            }
            if(practice&&q.id().equals("P61")){
                Path file=projects.resolve(q.code()).resolve("Test.java");
                if(Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)
                        &&(Files.readString(file).contains("Practice P44    最少硬币数")||weightedGraph(file))){
                    var state=new Properties();
                    Path progress=home.resolve("progress.properties");
                    if(Files.exists(progress))try(var in=Files.newInputStream(progress)){state.load(in);}
                    PracticeFiles.restoreOne(home,q,"progress.properties",state);
                }
            }
            if(!previous.containsKey(q.id())&&!v157.containsKey(q.id()))continue;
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
            String[] meta=previous.getOrDefault(q.id(),v157.get(q.id()));
            String fingerprint=digest(frame);
            String compact=digest(frame.replaceAll("\\s+"," "));
            String[] newer=recent.get(q.id());
            String[] latest=last.get(q.id());
            if(latest!=null&&(latest[1].equals(fingerprint)||latest[3].equals(compact)))newer=latest;
            String[] prior=v161.get(q.id());
            if(prior!=null&&(prior[1].equals(fingerprint)||prior[3].equals(compact)))newer=prior;
            String[] v=v157.get(q.id());
            boolean from157=v!=null&&(v[1].equals(fingerprint)||v[3].equals(compact));
            if(from157)newer=v;
            String[] preview=recent.get(q.id()+"-preview");
            if(preview!=null&&(preview[1].equals(fingerprint)||preview[3].equals(compact)))newer=preview;
            if(newer!=null&&(newer[1].equals(fingerprint)||newer[3].equals(compact)))meta=newer;
            else if(!meta[1].equals(fingerprint)&&!fingerprint.equals(known.get(q.id()))&&
                    !meta[3].equals(compact))continue;
            var cases=Files.readAllLines(input);
            if(!digest(String.join("\n",cases)).equals(meta[2]) &&
               !(q.id().equals("P06")&&cases.equals(q.cases().subList(0,9))) &&
               !cases.equals(q.cases()))continue;
            // The former radix and stream interfaces cannot be graded with these new drivers.
            boolean radix=from157&&q.id().equals("P12");
            boolean replaced=q.id().equals("P10")||radix;
            String next=replaced?t:old.substring(0,start)+t.substring(t.indexOf(HEADER),t.indexOf(Engine.BEGIN))
                +m.group()+t.substring(t.indexOf(Engine.END)+Engine.END.length());
            try{if(!replaced&&!Engine.extract(old).equals(Engine.extract(next)))continue;}
            catch(IllegalArgumentException malformed){continue;}
            // Update the old unfilled helper declaration without rewriting a learner's solution.
            if(q.id().equals("P36")){
                int begin=next.indexOf(m.group());
                String body=m.group().replaceFirst(
                    "(\\bboolean\\s+checkHelper\\s*\\(\\s*)int\\s*\\[\\s*\\]\\s+pre(?=\\s*,\\s*TreeNode\\s+x\\s*\\)\\s*\\{\\s*\\})",
                    "$1TreeNode pre");
                next=next.substring(0,begin)+body+next.substring(begin+m.group().length());
            }
            if(q.id().equals("P15")){
                int begin=next.indexOf(m.group());
                String body=m.group().replaceFirst(
                    "\\bint\\s+productOdd\\s*\\(\\s*int\\s*\\[\\s*\\]\\s+a\\s*,\\s*int\\s+n\\s*\\)(?=\\s*\\{\\s*\\})",
                    "int productOdd(int a)");
                next=next.substring(0,begin)+body+next.substring(begin+m.group().length());
            }
            if(q.code().equals("P48")||q.code().equals("P50")){
                int begin=next.indexOf(m.group());
                StringBuilder body=new StringBuilder(m.group());
                Matcher names=Pattern.compile("\\bVertexx\\b").matcher(JavaPad.masked(m.group()));
                int removed=0;
                while(names.find()){
                    body.deleteCharAt(names.end()-1-removed);
                    removed++;
                }
                next=next.substring(0,begin)+body+next.substring(begin+m.group().length());
            }
            if(from157&&q.id().equals("P59")){
                int begin=next.indexOf(m.group());
                String body=m.group().replaceAll("\\bIsBST(?=\\s*\\()","isBST");
                next=next.substring(0,begin)+body+next.substring(begin+m.group().length());
            }
            if(backup==null){
                Path backups=Files.createDirectories(home.resolve("backups"));
                if(!Files.isDirectory(backups,LinkOption.NOFOLLOW_LINKS))throw new IOException("请检查备份目录");
                backup=Files.createTempDirectory(backups,"before-1.6.5-");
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
            if(radix){
                Path progress=home.resolve("progress.properties");
                if(practice&&Files.isRegularFile(progress,LinkOption.NOFOLLOW_LINKS)){
                    var state=new Properties();
                    try(var in=Files.newInputStream(progress)){state.load(in);}
                    state.remove(q.id());
                    state.remove(q.id()+".stamp");
                    PracticeFiles.store(progress,state);
                }
                for(String name:List.of("output.dat","output.check"))
                    if(Files.isRegularFile(out.resolve(name)))Files.deleteIfExists(d.resolve(name));
            }
            replace(input,q.get("input.dat"));
            replace(file,next);
        }
        return backup;
    }
}
