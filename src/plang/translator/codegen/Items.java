package plang.translator.codegen;

import java.util.Objects;

import static plang.interpreter.OPCodeList.*;

public final class Items {
    private final Code mCode;

    private final RandomDest randomDest;
    private final Dead dead;
    private final Alive alive;

    Items(Code code) {
        mCode = Objects.requireNonNull(code);
        randomDest = new RandomDest();
        alive = new Alive();
        dead = new Dead();
    }

    RandomDest randomDest() {
        return randomDest;
    }

    StableDest stableDest(StableItem item) {
        return new StableDest(item);
    }

    StableDest retDest() {
        return stableDest(new OneTimeItem(0));
    }
    StableItem stable(int index) {
        return new StableItem(index);
    }

    CondItem cond(Dest dest) {
        return new CondItem(jmp_z, dest);
    }

    Alive alive() { return alive; }
    Dead dead() { return dead; }

    /**
     * Слот для записи.
     */
    abstract class Dest {
        /**
         * Подготавливает слот к использованию. Может создаваться новый одноразовый слот.
         */
        Item prepare() {
            throw new UnsupportedOperationException(getClass().getName());
        }

        /**
         * Присваивает в слот значение из пула констант.
         *
         * @param value Значение константы.
         * @return Слот со значением константы.
         */
        Item storeConst(long value) {
            throw new UnsupportedOperationException(getClass().getName());
        }

        /**
         * Присваивает в слот значение из переменной.
         *
         * @param stableIndex Индекс переменной.
         * @return Слот со значением переменной.
         */
        Item storeStable(int stableIndex) {
            throw new UnsupportedOperationException(getClass().getName());
        }
    }

    /**
     * Прямой слот. Запись в любую свободную ячейку памяти.
     */
    public class RandomDest extends Dest {
        @Override
        Item prepare() {
            return new OneTimeItem();
        }

        @Override
        Item storeStable(int stableIndex) {
            return new StableItem(stableIndex);
        }

        @Override
        Item storeConst(long value) {
            Item item = prepare();
            if (-1L <= value && value <= 2L) {
                mCode.emitter().emitWithByte(const_0 + (int) value, item.index());
            } else {
                mCode.emitter().emitWithShortAndByte(load, mCode.constTable().lookup(value), item.index());
            }
            return item;
        }
    }

    /**
     * Слот переменной. Запись будет осуществляться в переменную.
     */
    class StableDest extends Dest {
        private final StableItem _item;

        StableDest(StableItem item) {
            _item = item;
        }

        @Override
        Item prepare() { return _item; }

        @Override
        Item storeStable(int stableIndex) {
            Item item = prepare();
            int destIndex = item.index();
            if (stableIndex != destIndex) {
                mCode.emitter().emitWith2Bytes(mov, stableIndex, destIndex);
            }
            return item;
        }

        @Override
        Item storeConst(long value) {
            Item item = prepare();
            if (-1L <= value && value <= 2L) {
                mCode.emitter().emitWithByte(const_0 + (int) value, item.index());
            } else {
                mCode.emitter().emitWithShortAndByte(load, mCode.constTable().lookup(value), item.index());
            }
            return item;
        }
    }

    /**
     * Слот - это функциональная единица для манипуляции регистрами.
     */
    public abstract class Item {

        /**
         * Превращает слот в логический.
         */
        CondItem toCond(Dest dest) {
            throw new UnsupportedOperationException(getClass().getName());
        }

        /**
         * Объявляет регистр использованным.
         * После этого регистр может автоматически освободиться.
         */
        public Item use() {
            throw new UnsupportedOperationException(getClass().getName());
        }

        /**
         * Возвращает индекс слота.
         */
        public int index() {
            throw new UnsupportedOperationException(getClass().getName());
        }

        boolean alive() { return this instanceof Alive; }
    }

    /**
     * Стабильный слот. Это переменная. Индекс не освобождается.
     */
    class StableItem extends Item {
        private final int _index;

        StableItem() {
            _index = mCode.arena().acquire();
        }

        StableItem(int index) {
            if ((index & ~0xff) != 0) {
                throw new IllegalArgumentException("Illegal index: " + index);
            }
            _index = index;
        }


        StableDest toDest() {
            return new StableDest(this);
        }

        @Override
        CondItem toCond(Dest dest) {
            int unitIndex = mCode.arena().acquire();
            use();
            mCode.emitter().emitWithByte(const_0, unitIndex);
            mCode.emitter().emitWith2Bytes(cmp_ne, index(), unitIndex);
            mCode.arena().release(unitIndex);
            return new CondItem(jmp_z, dest);
        }

        @Override
        public Item use() { return this; }

        @Override
        public int index() { return _index; }
    }

    /**
     * Одноразовый слот.
     * Служит для разовых операций, таких как сложение.
     * Индекс тоже одноразовый и становится недействительным после использования.
     */
    class OneTimeItem extends StableItem {
        OneTimeItem() { super(); }
        OneTimeItem(int index) { super(index); }

        @Override
        public Item use() {
            mCode.arena().release(index());
            return this;
        }
    }

    /**
     * Слот над логическим значением.
     */
    class CondItem extends Item {
        private int _opcode;
        private Dest _dest;
        private Mark _trueJumps;
        private Mark _falseJumps;

        CondItem(int opcode, Dest dest) {
            _opcode = opcode;
            _dest = dest;
        }

        CondItem negate() {
            _opcode = OPCodes.negate(_opcode);
            Mark tmp = _falseJumps;
            _falseJumps = _trueJumps;
            _trueJumps = tmp;
            return this;
        }

        Mark emitFalseJump() {
            Mark mark = mCode.jump(_opcode, _falseJumps);
            mCode.close(_trueJumps);
            return mark;
        }

        Mark emitTrueJump() {
            Mark mark = mCode.jump(OPCodes.negate(_opcode), _trueJumps);
            mCode.close(_falseJumps);
            return mark;
        }

        CondItem coalesceTrueJumps(Mark trueJumps) {
            _trueJumps = Mark.merge(_trueJumps, trueJumps);
            return this;
        }

        CondItem coalesceFalseJumps(Mark falseJumps) {
            _falseJumps = Mark.merge(_falseJumps, falseJumps);
            return this;
        }

        @Override
        public CondItem toCond(Dest dest) {
            _dest = dest;
            return this;
        }

        @Override
        public Item use() {
            Item item = _dest.prepare();
            Mark elseMark = mCode.jump(_opcode, _falseJumps);
            mCode.close(_trueJumps);
            mCode.emitter().emitWithByte(const_1, item.index());
            Mark exitMark = mCode.jump(jump, null);
            mCode.close(elseMark);
            mCode.emitter().emitWithByte(const_0, item.index());
            mCode.close(exitMark);
            return item;
        }
    }

    class Alive extends Item {
        @Override
        public Item use() {
            return this;
        }
    }

    class Dead extends Item {
        @Override
        public Item use() {
            return this;
        }
    }

    public static boolean isAlive(Item item) {
        return !(item instanceof Dead);
    }
}
