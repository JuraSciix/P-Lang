package plang.translator;

import java.util.Objects;

public final class Name {
    public final CharSequence value;

    public int enterId = Ast.ENTER_INVALID;

    public Name(CharSequence value) {
        this.value = Objects.requireNonNull(value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        if (obj == this) {
            return true;
        }
        if (obj == null || obj.getClass() != getClass()) {
            return false;
        }
        Name name = (Name) obj;
        return value.equals(name.value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}