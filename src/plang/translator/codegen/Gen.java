package plang.translator.codegen;

import plang.translator.Ast;
import plang.translator.Ast.*;
import plang.translator.Name;
import plang.translator.TranslatorException;
import plang.translator.codegen.Items.*;

import static plang.interpreter.OPCodeList.*;
import static plang.translator.codegen.AstInfo.opcodeFromTag;

public class Gen extends Visitor {
    private final Code mCode;
    private final Items mItems;

    Item resultItem;
    Dest destItem;

    public Gen(Code code) {
        this(code, new Items(code));
    }

    public Gen(Code code, Items items) {
        mCode = code;
        mItems = items;
    }

    public Item gen(Stmt stmt) {
        return gen(stmt, mItems.randomDest());
    }

    Item gen(Stmt stmt, Dest dest) {
        Dest prevDest = destItem;
        Item prevResult = resultItem;

        try {
            destItem = dest;
            resultItem = null;
            stmt.accept(this);
            return resultItem;
        } finally {
            destItem = prevDest;
            resultItem = prevResult;
        }
    }

    @Override
    public void compound(Compound tree) {
        boolean alive = true;
        for (Stmt child : tree.children) {
            Item item = gen(child).use();
            if (!Items.isAlive(item)) {
                alive = false;
                break;
            }
        }
        resultItem = alive ? mItems.alive() : mItems.dead();
    }

    @Override
    public void conditional(Conditional tree) {
        Mark test = gen(tree.test).toCond(null).emitFalseJump();
        boolean thenAlive = gen(tree.body).use().alive();
        if (tree.elseBody != null) {
            Mark exitMark = mCode.jump(jump, null);
            mCode.close(test);
            boolean elseAlive = gen(tree.elseBody).use().alive();
            mCode.close(exitMark);
            resultItem = thenAlive || elseAlive ? mItems.alive() : mItems.dead();
        } else {
            mCode.close(test);
            resultItem = mItems.alive();
        }
    }

    @Override
    public void whileLoop(WhileLoop tree) {
        int startBci = mCode.emitter().top();
        Mark test = gen(tree.test).toCond(null).emitFalseJump();
        gen(tree.body).use();
        mCode.close(mCode.jump(jump, null), startBci);
        mCode.close(test);
        resultItem = mItems.alive();
    }

    @Override
    public void returnOp(Return tree) {
        // Запоминаем состояние нулевого регистра, чтобы вернуть его после инструкции.
        boolean test = mCode.arena().test(0);
        StableDest dest = mItems.retDest();
        if (tree.expr != null) {
            gen(tree.expr, dest).use();
        } else {
            dest.storeConst(0L).use();
        }
        mCode.emitter().emit(ret);
        resultItem = mItems.dead();
        // Возвращаем состояние регистра
        mCode.arena().reset(0, test);
    }

    @Override
    public void asg(Asg tree) {
        if (tree.name.enterId == Ast.ENTER_INVALID)
            tree.name.enterId = mCode.arena().acquire();
        StableItem item = mItems.stable(tree.name.enterId);
        // Вызывать `use()` не обязательно, так как `gen(...)` вернёт `item`.
        gen(tree.expr, item.toDest());
        resultItem = item;
    }

    @Override
    public void binaryOp(BinaryOp tree) {
        switch (tree.tag) {
            case CON: {
                Mark falseJumps = gen(tree.lhs).toCond(null).emitFalseJump();
                resultItem = gen(tree.rhs).toCond(destItem).coalesceFalseJumps(falseJumps);
                break;
            }

            case DIS: {
                Mark trueJumps = gen(tree.lhs).toCond(null).emitTrueJump();
                resultItem = gen(tree.rhs).toCond(destItem).coalesceTrueJumps(trueJumps);
                break;
            }

            case CMP_EQ: case CMP_NE:
            case CMP_LT: case CMP_GE:
            case CMP_GT: case CMP_LE: {
                Item lhsItem = gen(tree.lhs);
                Item rhsItem = gen(tree.rhs);
                int lhsIndex = lhsItem.use().index();
                int rhsIndex = rhsItem.use().index();
                mCode.emitter().emitWith2Bytes(opcodeFromTag(tree.tag), lhsIndex, rhsIndex);
                resultItem = mItems.cond(destItem);
                break;
            }

            default: {
                Item lhsItem = gen(tree.lhs);
                Item rhsItem = gen(tree.rhs);
                Item outItem = destItem.prepare();
                mCode.emitter().emitWith3Bytes(
                        opcodeFromTag(tree.tag), lhsItem.index(), rhsItem.index(), outItem.index());
                resultItem = outItem;
            }
        }
    }

    @Override
    public void unaryOp(UnaryOp tree) {
        Item item = gen(tree.expr, destItem);
        switch (tree.tag) {
            case NOT:
                resultItem = item.toCond(destItem).negate();
                break;
            case NEG:
                int index = item.index();
                mCode.emitter().emitWithByte(neg, index);
                resultItem = item;
                break;
        }
    }

    @Override
    public void value(Value tree) {
        switch (tree.tag) {
            case VAR: {
                Name name = (Name) tree.value;
                if (name.enterId == Ast.ENTER_INVALID) {
                    throw new TranslatorException("Unresolved variable " + name);
                }
                resultItem = destItem.storeStable(name.enterId);
                break;
            }

            case INT: {
                long value = (long) tree.value;
                resultItem = destItem.storeConst(value);
                break;
            }
        }
    }

    @Override
    public void parens(Parens tree) {
        // Вызывать gen() не обязательно.
        // Скобки абсолютно прозрачны для этого метода
        tree.expr.accept(this);
    }
}
