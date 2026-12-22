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
            """.formatted(q.id()));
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
        Path current=projects.resolve(q.id());
        boolean exists=Files.exists(current,LinkOption.NOFOLLOW_LINKS);
        if(exists)visit(current,false);
        Path fresh=Files.createTempDirectory(projects,".restore-"+q.id()+"-");
        Path backup=backups.resolve(q.id()+"-"+System.currentTimeMillis());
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
            for (var q:Engine.tasks(true)) blank(fresh.resolve(q.id()),q);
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
