package emu.grasscutter.scripts.constants;

/** What happens to the parts of a flow suite that are already there when the suite is added. */
public enum FlowSuiteOperatePolicy {
    DEFAULT, // They stay as they are.
    COMPLETE // They get the state the suite gives them.
}
