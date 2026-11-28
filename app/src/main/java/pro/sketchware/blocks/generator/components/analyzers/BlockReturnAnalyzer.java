package pro.sketchware.blocks.generator.components.analyzers;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.stmt.*;

import java.util.Arrays;
import java.util.List;

public class BlockReturnAnalyzer { // Taken from JavaCode2Blocks PR #1641

    private static final List<Class<?>> SUPPORTED_STATEMENTS = Arrays.asList(
            ReturnStmt.class,
            BreakStmt.class,
            IfStmt.class,
            SwitchStmt.class,
            BlockStmt.class
    );

    private boolean hasAnyMissingReturn(Statement stmt) {
        return !alwaysReturns(stmt);
    }

    public boolean hasAnyMissingReturn(String eventCode) {
        try {
            BlockStmt body = StaticJavaParser.parseBlock("{" + eventCode + "}");
            for (Statement statement : body.getStatements()) {
                if (!SUPPORTED_STATEMENTS.contains(statement.getClass())) {
                    return false;
                }
            }
            return hasAnyMissingReturn(body);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean alwaysReturns(Statement stmt) {
        if (stmt instanceof ReturnStmt) return true;
        if (stmt instanceof BreakStmt) return false;

        if (stmt instanceof BlockStmt block) {
            for (Statement statement : block.getStatements()) {
                if (alwaysReturns(statement)) return true;
            }
            return false;
        }

        if (stmt instanceof IfStmt ifStmt) {
            if (ifStmt.getElseStmt().isPresent()) {
                return alwaysReturns(ifStmt.getThenStmt()) &&
                        alwaysReturns(ifStmt.getElseStmt().get());
            } else {
                return false;
            }
        }

        if (stmt instanceof SwitchStmt switchStmt) {
            boolean hasDefault = false;
            List<SwitchEntry> entries = switchStmt.getEntries();

            for (int i = 0; i < entries.size(); i++) {
                SwitchEntry entry = entries.get(i);
                if (entry.getLabels().isEmpty()) {
                    hasDefault = true;
                }

                // Empty case labels fall through to the next entry unless this is the last entry.
                if (entry.getStatements().isEmpty() && i < entries.size() - 1) {
                    continue;
                }

                boolean foundReturn = false;
                for (Statement s : entry.getStatements()) {
                    if (containsBreak(s)) {
                        return false;
                    }
                    if (alwaysReturns(s)) {
                        foundReturn = true;
                        break;
                    }
                }

                if (!foundReturn) {
                    return false;
                }
            }

            return hasDefault;
        }

        return false;
    }

    private boolean containsBreak(Statement stmt) {
        if (stmt instanceof BreakStmt) {
            return true;
        }
        if (stmt instanceof BlockStmt block) {
            for (Statement statement : block.getStatements()) {
                if (containsBreak(statement)) {
                    return true;
                }
            }
            return false;
        }
        if (stmt instanceof IfStmt ifStmt) {
            if (containsBreak(ifStmt.getThenStmt())) {
                return true;
            }
            return ifStmt.getElseStmt().isPresent() && containsBreak(ifStmt.getElseStmt().get());
        }
        return false;
    }
}
