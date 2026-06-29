package com.calltree;

import com.calltree.cli.CallTreeCommand;
import picocli.CommandLine;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        int exit = new CommandLine(new CallTreeCommand()).execute(args);
        System.exit(exit);
    }
}
