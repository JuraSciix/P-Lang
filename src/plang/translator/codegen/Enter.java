package plang.translator.codegen;

import plang.translator.Ast;
import plang.translator.Ast.Visitor;

public class Enter extends Visitor {

    @Override
    public void parens(Ast.Parens tree) {
        tree.expr.accept(this);
    }

    @Override
    public void value(Ast.Value tree) {

    }

    @Override
    public void unaryOp(Ast.UnaryOp tree) {
        super.unaryOp(tree);
    }

    @Override
    public void binaryOp(Ast.BinaryOp tree) {
        super.binaryOp(tree);
    }

    @Override
    public void asg(Ast.Asg tree) {
        super.asg(tree);
    }

    @Override
    public void returnOp(Ast.Return tree) {
        super.returnOp(tree);
    }

    @Override
    public void whileLoop(Ast.WhileLoop tree) {
        super.whileLoop(tree);
    }

    @Override
    public void conditional(Ast.Conditional tree) {
        super.conditional(tree);
    }

    @Override
    public void compound(Ast.Compound tree) {
        super.compound(tree);
    }
}
