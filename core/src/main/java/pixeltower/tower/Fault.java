package pixeltower.tower;

/** 비행기에 생긴 긴급 결함 */
public final class Fault {
    final EmergencyKind kind;
    Fault(EmergencyKind kind) { this.kind = kind; }
    public EmergencyKind kind() { return kind; }
}
