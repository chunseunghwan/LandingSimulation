package pixeltower.game;

/** id → 고르게 퍼진 정수 (콜사인·기종을 id에서 결정적으로 고르기 위해) */
final class Mix {
    private Mix() {}

    static int of(int id, int salt) {
        int h = id * 0x9E3779B1 + salt;
        h ^= h >>> 16;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        h *= 0xC2B2AE35;
        h ^= h >>> 16;
        return h & 0x7FFFFFFF;
    }
}
