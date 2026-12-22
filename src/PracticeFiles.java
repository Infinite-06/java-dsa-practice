import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;

/** All mutable practice data lives under the application directory. */
final class PracticeFiles {
    static void blank(Path dir, Engine.Task q) throws IOException {
        Files.createDirectories(dir.resolve(".vscode"));
        Files.writeString(dir.resolve("Test.java"), q.template());
        Files.writeString(dir.resolve("input.dat"), q.get("input.dat"));
        Files.writeString(dir.resolve(".vscode/launch.json"), """
            {
              "version": "0.2.0",
              "configurations": [{
                "name": "Run %s", "type": "java", "request": "launch",
                "mainClass": "Test", "cwd": "${workspaceFolder}", "console": "integratedTerminal"
              }]
            }
            """.formatted(q.code()));
    }

    private static final String LAYOUT=".numbering-v2";
    private static final String COURSE=".course-v3";
    static void initialize(Path projects)throws IOException{
        Files.createDirectory(projects);
        for(var q:Engine.tasks(true))blank(projects.resolve(q.code()),q);
        Files.writeString(projects.resolve(LAYOUT),"2\n");
        Files.writeString(projects.resolve(COURSE),"3\n");
    }

    // Used by the Windows release builder. Never overwrite existing projects.
    public static void main(String[] args)throws IOException{
        if(args.length!=1)throw new IllegalArgumentException("Expected a new projects directory");
        initialize(Path.of(args[0]));
    }

    private static void migrateProject(Engine.Task q,Path from,Path to,Properties state,boolean numbered)throws Exception{
        if(Files.notExists(from)){blank(to,q);return;}
        try(var files=Files.walk(from)){
            for(Path file:files.toList()){
                Path dest=to.resolve(from.relativize(file));
                if(Files.isDirectory(file))Files.createDirectories(dest);
                else Files.copy(file,dest);
            }
        }
        if(numbered||q.code().equals(q.id()))return;
        Path source=to.resolve("Test.java"),check=to.resolve("output.check");
        String text=Files.readString(source);
        if(!text.contains("Practice "+q.id()+" "))throw new IOException("题号与原项目不符\n"+from);
        String rewritten=q.renumber(text);
        if(!Engine.extract(text).equals(Engine.extract(rewritten)))throw new IOException("本题作答区无法安全迁移\n"+from);
        String valid=null;
        if(Files.isRegularFile(check)&&Files.isRegularFile(to.resolve("output.dat"))&&Files.isRegularFile(to.resolve("input.dat"))){
            String stamp=Engine.stamp(to);
            if(stamp.equals(Files.readString(check).strip()))valid=stamp;
        }
        Files.writeString(source,rewritten);
        Path launch=to.resolve(".vscode/launch.json");
        if(Files.isRegularFile(launch)){
            String config=Files.readString(launch);
            Files.writeString(launch,config.replace("Run "+q.id()+"\"","Run "+q.code()+"\""));
        }
        // A stale output must remain stale. Only rebind a verified run if its code is unchanged.
        if(valid!=null){
            String updated=Engine.stamp(to);
            Files.writeString(check,updated);
            if(valid.equals(state.getProperty(q.id()+".stamp")))state.setProperty(q.id()+".stamp",updated);
        }
    }

    /** Switch all numbered folders together. The old projects and progress file remain in backups. */
    static Path upgrade(Path home)throws Exception{
        Path projects=home.resolve("projects"),progress=home.resolve("progress.properties");
        if(Files.isRegularFile(projects.resolve(COURSE)))return null;
        boolean numbered=Files.isRegularFile(projects.resolve(LAYOUT));
        if(Files.notExists(projects))throw new IOException("找不到 projects，请检查安装目录。");
        visit(projects,false);
        if(Files.exists(progress))visit(progress,false);
        Path backups=Files.createDirectories(home.resolve("backups"));
        var info=Files.readAttributes(backups,BasicFileAttributes.class,LinkOption.NOFOLLOW_LINKS);
        if(info.isOther()||info.isSymbolicLink()||!info.isDirectory())throw new IOException("备份目录不可用");
        Path backup=Files.createTempDirectory(backups,"before-1.3-");
        Path fresh=Files.createDirectory(backup.resolve("new")),old=backup.resolve("projects");
        boolean moved=false,installed=false;
        try{
            Properties state=new Properties();
            if(Files.exists(progress)){
                Files.copy(progress,backup.resolve("progress.properties"));
                try(var in=Files.newInputStream(progress)){state.load(in);}
            }
            for(var q:Engine.tasks(true)){
                Path from=projects.resolve(numbered?q.code():q.id()),to=fresh.resolve(q.code());
                if(Engine.revised(q)){
                    // Keep incompatible attempts intact in the backup. Never run an old
                    // submission against a different question or carry its grade forward.
                    blank(to,q);
                    state.remove(q.id());
                    state.remove(q.id()+".stamp");
                    continue;
                }
                migrateProject(q,from,to,state,numbered);
                String stamp=state.getProperty(q.id()+".stamp");
                if(stamp!=null && Files.isRegularFile(to.resolve("output.check")) &&
                        stamp.equals(Files.readString(to.resolve("output.check")).strip())){
                    try{
                        var grade=Engine.grade(q,to);
                        if(stamp.equals(grade.stamp()))state.setProperty(q.id(),Ui.num(grade.total()));
                    }catch(Exception stale){
                        // The old last score remains visible until a successful new run.
                    }
                }
            }
            for(var q:Engine.oldChoices())state.remove(q.id());
            Files.writeString(fresh.resolve(COURSE),"3\n");
            Files.writeString(fresh.resolve(LAYOUT),"2\n");
            Files.move(projects,old);moved=true;
            Files.move(fresh,projects);installed=true;
            if(Files.exists(progress))store(progress,state);
            return backup;
        }catch(Exception failure){
            try{
                if(installed)Files.move(projects,fresh);
                if(moved)Files.move(old,projects);
                discard(backup);
            }catch(IOException rollback){
                throw new IOException("迁移中断，请保留原文件并检查\n"+backup,rollback);
            }
            throw failure;
        }
    }

    static void store(Path file, Properties data) throws IOException {
        Path tmp=Files.createTempFile(file.getParent(), ".state-", ".tmp");
        try {
            try (var out=Files.newOutputStream(tmp)) { data.store(out,"Java practice"); }
            try {
                Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);
            }
        } finally { Files.deleteIfExists(tmp); }
    }

    /** Commit the new record only after the selected project has been replaced. */
    static Path restoreOne(Path base,Engine.Task q,String record,Properties next) throws IOException {
        next.remove(q.id());
        next.remove(q.id()+".stamp");
        if(!q.program()){
            store(base.resolve(record),next);
            return null;
        }
        Path projects=base.resolve("projects"),backups=base.resolve("backups");
        for(Path dir:List.of(projects,backups)){
            Files.createDirectories(dir);
            var attr=Files.readAttributes(dir,BasicFileAttributes.class,LinkOption.NOFOLLOW_LINKS);
            if(!attr.isDirectory()||attr.isOther()||attr.isSymbolicLink())
                throw new IOException("请检查项目和备份目录中的链接\n"+dir);
        }
        Path current=projects.resolve(q.code());
        boolean exists=Files.exists(current,LinkOption.NOFOLLOW_LINKS);
        if(exists)visit(current,false);
        Path fresh=Files.createTempDirectory(projects,".restore-"+q.code()+"-");
        Path backup=backups.resolve(q.code()+"-"+System.currentTimeMillis());
        boolean moved=false,installed=false;
        try{
            blank(fresh,q);
            if(exists){Files.move(current,backup);moved=true;}
            Files.move(fresh,current);
            installed=true;
            store(base.resolve(record),next);
            return moved?backup:null;
        }catch(Exception failure){
            try{
                if(installed)Files.move(current,fresh);
                if(moved)Files.move(backup,current);
                discard(fresh);
            }catch(IOException rollback){
                failure.addSuppressed(rollback);
                throw new IOException("恢复中断，请保留并检查以下目录\n"+current+"\n"+backup+"\n"+fresh,failure);
            }
            throw failure;
        }
    }

    // Reject links and Windows junctions before descending into a managed directory.
    private static void visit(Path root, boolean remove) throws IOException {
        Files.walkFileTree(root,new SimpleFileVisitor<Path>() {
            void check(Path p,BasicFileAttributes a) throws IOException {
                if (a.isSymbolicLink() || a.isOther()) throw new IOException("请先移除链接或挂载点\n"+p);
            }
            public FileVisitResult preVisitDirectory(Path p,BasicFileAttributes a) throws IOException {
                check(p,a);
                return FileVisitResult.CONTINUE;
            }
            public FileVisitResult visitFile(Path p,BasicFileAttributes a) throws IOException {
                check(p,a);
                if (remove) Files.delete(p);
                return FileVisitResult.CONTINUE;
            }
            public FileVisitResult postVisitDirectory(Path p,IOException e) throws IOException {
                if(e!=null) throw e;
                if(remove) Files.delete(p);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    // Only disposable directories created by this application are passed here.
    static void discard(Path staging) throws IOException { visit(staging,true); }

    /** Build first, swap on the same volume, roll back if any move fails. */
    static Path restore(Path home) throws IOException {
        List<String> names=List.of("projects","backups","exams","progress.properties","progress.tmp");
        List<Path> old=new ArrayList<>();
        for (String name:names) {
            Path path=home.resolve(name);
            if (Files.notExists(path,LinkOption.NOFOLLOW_LINKS)) continue;
            visit(path,false);
            old.add(path);
        }
        Path staging=Files.createTempDirectory(home,".restore-");
        Path fresh=staging.resolve("new");
        List<Path> moved=new ArrayList<>();
        try {
            initialize(fresh);
            for (Path path:old) {
                Files.move(path,staging.resolve(path.getFileName()));
                moved.add(path);
            }
            Files.move(fresh,home.resolve("projects"));
        } catch (Exception e) {
            Collections.reverse(moved);
            try {
                for (Path path:moved) Files.move(staging.resolve(path.getFileName()),path);
                discard(staging);
            } catch (IOException failed) {
                throw new IOException("恢复中断，请保留以下目录中的原文件\n"+staging+"\n"+failed.getMessage(),e);
            }
            throw e;
        }
        try { discard(staging); return null; }
        catch (IOException cleanup) { return staging; }
    }
}
