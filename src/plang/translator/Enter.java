package plang.translator;

import plang.translator.Ast.*;

public class Enter extends Visitor {

    @Override
    public void parens(Parens tree) {
        tree.expr.accept(this);
    }

    @Override
    public void value(Value tree) {
        super.value(tree);
    }

    @Override
    public void unaryOp(UnaryOp tree) {
        super.unaryOp(tree);
    }

    @Override
    public void binaryOp(BinaryOp tree) {
        super.binaryOp(tree);
    }

    @Override
    public void asg(Asg tree) {
        super.asg(tree);
    }

    @Override
    public void returnOp(Return tree) {
        super.returnOp(tree);
    }

    @Override
    public void whileLoop(WhileLoop tree) {
        super.whileLoop(tree);
    }

    @Override
    public void conditional(Conditional tree) {
        super.conditional(tree);
    }

    @Override
    public void compound(Compound tree) {
        super.compound(tree);
    }
}
