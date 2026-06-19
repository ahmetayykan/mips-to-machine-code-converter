import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.*;
import java.util.List;

public class MIPSConverter {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}

class MainFrame extends JFrame {
    private JTextArea inputArea;
    private JTable outputTable;
    private JButton convertButton;
    private DefaultTableModel tableModel;

    public MainFrame() {
        setTitle("MIPS to Machine Code Converter");
        setSize(800, 400);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        inputArea = new JTextArea();
        String[] columnNames = {"Address", "Machine Code"};
        tableModel = new DefaultTableModel(columnNames, 0);
        outputTable = new JTable(tableModel);
        convertButton = new JButton("Convert");

        JPanel centerPanel = new JPanel(new GridLayout(1, 2));
        centerPanel.add(new JScrollPane(inputArea));
        centerPanel.add(new JScrollPane(outputTable));

        add(new JLabel("MIPS Assembly Input (with labels):"), BorderLayout.NORTH);
        add(centerPanel, BorderLayout.CENTER);
        add(convertButton, BorderLayout.SOUTH);

        convertButton.addActionListener(e -> convertAssembly());
    }

    private void convertAssembly() {
        String source = inputArea.getText();
        MIPSAssembler assembler = new MIPSAssembler();
        List<String> result = assembler.assemble(source);
        tableModel.setRowCount(0);
        for (String line : result) {
            if (line.contains(":")) {
                String[] parts = line.split(": ");
                if (parts.length == 2) {
                    tableModel.addRow(new Object[]{parts[0], parts[1]});
                }
            }
        }
    }
}

class MIPSAssembler {
    private final Map<String, Integer> labelAddressMap = new HashMap<>();
    private final Map<String, String> registerMap = new HashMap<>();
    private final int START_ADDRESS = 0x00400000;

    public MIPSAssembler() {
        String[] names = {"$zero","$at","$v0","$v1","$a0","$a1","$a2","$a3",
                "$t0","$t1","$t2","$t3","$t4","$t5","$t6","$t7",
                "$s0","$s1","$s2","$s3","$s4","$s5","$s6","$s7",
                "$t8","$t9","$k0","$k1","$gp","$sp","$fp","$ra"};
        for (int i = 0; i < names.length; i++)
            registerMap.put(names[i], String.format("%05d", Integer.parseInt(Integer.toBinaryString(i))));
    }

    public List<String> assemble(String input) {
        List<String> lines = Arrays.asList(input.split("\\n"));
        List<String> result = new ArrayList<>();
        List<String> pureInstructions = new ArrayList<>();

        int address = START_ADDRESS;
        for (String line : lines) {
            String clean = line.trim();
            if (clean.endsWith(":")) {
                String label = clean.substring(0, clean.length() - 1);
                labelAddressMap.put(label, address);
            } else if (!clean.isEmpty()) {
                pureInstructions.add(clean);
                address += 4;
            }
        }

        address = START_ADDRESS;
        for (String instr : pureInstructions) {
            String hex = encode(instr, address);
            result.add(String.format("0x%08X : %s", address, hex));
            address += 4;
        }

        return result;
    }

    private String encode(String line, int currentAddress) {
        try {
            String[] tokens = line.replace(",", "").split("\\s+");
            String op = tokens[0];

            switch (op) {
                case "add": case "sub": case "and": case "or": {
                    String funct = switch (op) {
                        case "add" -> "100000";
                        case "sub" -> "100010";
                        case "and" -> "100100";
                        default -> "100101";
                    };
                    String rd = registerMap.get(tokens[1]);
                    String rs = registerMap.get(tokens[2]);
                    String rt = registerMap.get(tokens[3]);
                    return toHex("000000" + rs + rt + rd + "00000" + funct);
                }
                case "sll": case "srl": {
                    String funct = op.equals("sll") ? "000000" : "000010";
                    String rd = registerMap.get(tokens[1]);
                    String rt = registerMap.get(tokens[2]);
                    String shamt = String.format("%05d", Integer.parseInt(Integer.toBinaryString(Integer.parseInt(tokens[3]))));
                    return toHex("000000" + "00000" + rt + rd + shamt + funct);
                }
                case "addi": {
                    String rt = registerMap.get(tokens[1]);
                    String rs = registerMap.get(tokens[2]);
                    String imm = to16BitSigned(Integer.parseInt(tokens[3]));
                    return toHex("001000" + rs + rt + imm);
                }
                case "andi": {
                    String rt = registerMap.get(tokens[1]);
                    String rs = registerMap.get(tokens[2]);
                    int immVal = Integer.parseInt(tokens[3]);
                    String imm = String.format("%016d", Long.parseLong(Integer.toBinaryString(immVal)));
                    return toHex("001100" + rs + rt + imm);
                }
                case "beq": case "bne": {
                    String opcode = op.equals("beq") ? "000100" : "000101";
                    String rs = registerMap.get(tokens[1]);
                    String rt = registerMap.get(tokens[2]);
                    String label = tokens[3];
                    int target = labelAddressMap.get(label);
                    int offset = (target - currentAddress - 4) / 4;
                    String imm = to16BitSigned(offset);
                    return toHex(opcode + rs + rt + imm);
                }
                case "blez": case "bgtz": {
                    String opcode = op.equals("blez") ? "000110" : "000111";
                    String rs = registerMap.get(tokens[1]);
                    String rt = "00000";
                    String label = tokens[2];
                    int target = labelAddressMap.get(label);
                    int offset = (target - currentAddress - 4) / 4;
                    String imm = to16BitSigned(offset);
                    return toHex(opcode + rs + rt + imm);
                }
                case "lw": case "sw": {
                    String opcode = op.equals("lw") ? "100011" : "101011";
                    String rt = registerMap.get(tokens[1]);
                    String[] offsetBase = tokens[2].split("[()]");
                    String offset = to16BitSigned(Integer.parseInt(offsetBase[0]));
                    String base = registerMap.get(offsetBase[1]);
                    return toHex(opcode + base + rt + offset);
                }
                case "j": case "jal": {
                    String opcode = op.equals("j") ? "000010" : "000011";
                    int labelAddr = labelAddressMap.get(tokens[1]);
                    int wordAddr = (labelAddr >>> 2);
                    String addrBin = String.format("%26s", Integer.toBinaryString(wordAddr)).replace(' ', '0');
                    return toHex(opcode + addrBin);
                }
                default:
                    return "INVALID";
            }
        } catch (Exception e) {
            return "INVALID";
        }
    }

    private String toHex(String binary) {
        int decimal = (int) Long.parseLong(binary, 2);
        return String.format("0x%08X", decimal);
    }

    private String to16BitSigned(int value) {
        value &= 0xFFFF;
        return String.format("%016d", Long.parseLong(Integer.toBinaryString(value))).substring(0, 16);
    }
}
