package org.skysongdev.skysongitems.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.md_5.bungee.api.ChatColor;

import org.skysongdev.skysongitems.api.ExtraLorePosition;
import org.skysongdev.skysongitems.api.LoreSection;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TextParser {
    // The same shared instance the plugin exposes through getMiniMessage(); referenced
    // directly so the parser does not need a running plugin and can be unit tested.
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private static final Map.Entry<Integer, String> PHYSCOLOR = new AbstractMap.SimpleEntry<>(0, "<gray>");
    private static final Map.Entry<Integer, String> FUNCCOLOR = new AbstractMap.SimpleEntry<>(1, "<#424242>");
    private static final Map.Entry<Integer, String> SKILLCOLOR = new AbstractMap.SimpleEntry<>(2, "<#81a871>");

    private static final Map<Integer, String> COLOR_MAP = Map.ofEntries(PHYSCOLOR, FUNCCOLOR, SKILLCOLOR);


    private static final Map.Entry<Integer, String> PREPHYSCOLOR = new AbstractMap.SimpleEntry<>(0, "&7");
    private static final Map.Entry<Integer, String> PREFUNCCOLOR = new AbstractMap.SimpleEntry<>(1, "&#424242");
    private static final Map.Entry<Integer, String> PRESKILLCOLOR = new AbstractMap.SimpleEntry<>(2, "&#81A871");

    private static final Map<Integer, String> PRE_COLOR_MAP = Map.ofEntries(PREPHYSCOLOR, PREFUNCCOLOR, PRESKILLCOLOR);

    public static final int MAX_CHARACTERS = 45;

    private static final Pattern STYLE_CODE = Pattern.compile("&#[A-Fa-f0-9]{6}|&[A-Fa-fK-Ok-o0-9]");
    private static final String FORMAT_CODES = "klmnoKLMNO";

    /**
     * The MiniMessage colour of the lore section at this position; the physical section's
     * colour after the traits, where there is no section.
     */
    public static String colorOf(ExtraLorePosition position) {
        LoreSection section = position.section();
        return COLOR_MAP.get(section == null ? 0 : section.ordinal());
    }

    //TODO: Edit ParseText to become a Transition Function
    public static List<String> TranslateFromLore(List<String> inputlore, String input) {
        String deletedLines = (input == null) ? "000" : input;
        List<String> parsedList = new ArrayList<String>();
        int index = 0;
        String buffer = "";
        String colorBuffer = "";
        StringBuilder interpreter = new StringBuilder(deletedLines);
        parsedList.add(COLOR_MAP.get(0) + "[Not Set]");
        parsedList.add(COLOR_MAP.get(1) + "[Not Set]");
        parsedList.add(COLOR_MAP.get(2) + "[Not Set]");
        if(inputlore == null){
            return parsedList;
        }
        if(interpreter.charAt(0) == '1'){
            index++;
            if(interpreter.charAt(1) == '1'){
                index++;
                if(interpreter.charAt(2) == '1'){
                    return parsedList;
                }
            }
        }
        for(int i = 0; i < inputlore.size() && index < 3; i++){
            if(Objects.equals(inputlore.get(i), ChatColor.of("#190898").toString())){
                if(buffer.isEmpty())
                    buffer = COLOR_MAP.get(i) + "[Not Set]\n";
                parsedList.set(index, buffer.substring(0, buffer.length()-1));
                index++;
                if(index < 2 && interpreter.charAt(index) == '1')
                    index++;
                buffer = "";
                continue;
            }
            if(interpreter.charAt(index) == '1'){
                continue;
            }
            colorBuffer = revertColor(inputlore.get(i));
            buffer = buffer.concat(colorBuffer + "\n");
        }
        if(index < 3 && interpreter.charAt(index) == '0'){
            parsedList.set(index, buffer.substring(0, buffer.length()-1));
        }

        return parsedList;
    }

    //TODO: Edit TranslateToLore to use MiniMessage Formatting and return a List<Component>
    public static List<Component> TranslateToLore(List<String> inputParsedText, String deletionInput) {
        //Is the input null because the item that you got it from has no deletedLines tag? If so, set it to "000"
        String deletedLines = (deletionInput == null || deletionInput.isEmpty()) ? "000" : deletionInput;
        List<Component> translatedLore = new ArrayList<Component>();
        List<String> buffer;
        int index = 0;
        String colorBuffer = "";
        StringBuilder interpreter = new StringBuilder(deletedLines);

        for (int i = 0; i < inputParsedText.size(); i++) {
            if(interpreter.charAt(i) == '0'){
                buffer = Arrays.asList(inputParsedText.get(i).split("\n"));
                for (String s : buffer) {
                    colorBuffer = translateColorCodes(s);
                    colorBuffer = translateHexColorCodes("&#", "", colorBuffer);
                    translatedLore.add(MINI_MESSAGE.deserialize(colorBuffer).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.byBoolean(false)));
                }
                translatedLore.add(MINI_MESSAGE.deserialize(""));
            }
        }
        if(!translatedLore.isEmpty()){
            translatedLore.remove(translatedLore.size() - 1);
        }
        return translatedLore;
    }

    //TODO: Edit manipulateSection to use MiniMessage Formatting
    //Modes: 0 -> Replace, 1 -> Concatenate, 2 -> Append Below Last Line
    public static List<String> manipulateSection(List<String> startingList, String[] inputLore, int blockIndex, int mode){
        List<String> splitLore = Arrays.asList(startingList.get(blockIndex).split("\n"));
        String buffer = (mode == 1) ? splitLore.getLast() : "";
        int wordCount = (mode == 1) ? stripColor(buffer).length() : 0;
        // The colour and formats the text is in where the last word ended, so a wrapped line goes on in them.
        String carriedStyle = "";
        final Pattern clearPattern = Pattern.compile("&-");

        for(String word : inputLore){
            if(clearPattern.matcher(word).find()){
                word = word.replaceAll("&-", "<reset>" + PRE_COLOR_MAP.get(blockIndex));
            }
            String hexedWord = TextParser.translateHexColorCodes("&#", "", word);
            hexedWord = translateColorCodes(hexedWord);
            String wordcopy = hexedWord;

            //Checks if this is the first word or if the sum of the current line and the word is greater than 45
            if((wordCount + stripColor(wordcopy).length() + 1) > 45 || buffer.isEmpty()){
                //It's greater or the first word, so we add a new line
                buffer = buffer.concat("\n" + COLOR_MAP.get(blockIndex) + carriedStyle);
                wordCount = 0;
            } else{
                //It's not, so we add a space
                buffer = buffer.concat(" ");
                wordCount++;
            }

            //Either way you are about to add the word to the buffer
            buffer = buffer.concat(translateColorCodes(hexedWord));
            wordCount += stripColor(wordcopy).length();
            carriedStyle = styleAfter(word, carriedStyle);
        }

        switch(mode){
            case 0:
                startingList.set(blockIndex, COLOR_MAP.get(blockIndex) + buffer.substring(1));
                break;
            case 1:
                splitLore.set(splitLore.size()-1, buffer);
                startingList.set(blockIndex, String.join("\n", splitLore));
                break;
            case 2:
                startingList.set(blockIndex, startingList.get(blockIndex).concat(buffer));
                break;
            default:
                break;
        }

        return startingList;
    }

    public static String translateHexColorCodes(String startTag, String endTag, String message)
    {
        final Pattern hexPattern = Pattern.compile(startTag + "([A-Fa-f0-9]{6})" + endTag);
        Matcher matcher = hexPattern.matcher(message);
        StringBuilder buffer = new StringBuilder(message.length() + 4 * 8);
        while (matcher.find())
        {
            String group = matcher.group(1);
            if(Objects.equals(group, "190898")){
                group = "190899";
            }
            matcher.appendReplacement(buffer, "<#" + group + ">");
        }
        return matcher.appendTail(buffer).toString();
    }

    public static String translateColorCodes(String message){
        Pattern colorPattern = Pattern.compile("&([A-Fa-fk-oK-O0-9])");
        Matcher matcher = colorPattern.matcher(message);
        StringBuilder buffer = new StringBuilder();
        while(matcher.find()){
            String group = matcher.group(1);
            switch(group.toLowerCase()){
                case "0":
                    matcher.appendReplacement(buffer, "<black>");
                    break;
                case "1":
                    matcher.appendReplacement(buffer, "<dark_blue>");
                    break;
                case "2":
                    matcher.appendReplacement(buffer, "<dark_green>");
                    break;
                case "3":
                    matcher.appendReplacement(buffer, "<dark_aqua>");
                    break;
                case "4":
                    matcher.appendReplacement(buffer, "<dark_red>");
                    break;
                case "5":
                    matcher.appendReplacement(buffer, "<dark_purple>");
                    break;
                case "6":
                    matcher.appendReplacement(buffer, "<gold>");
                    break;
                case "7":
                    matcher.appendReplacement(buffer, "<gray>");
                    break;
                case "8":
                    matcher.appendReplacement(buffer, "<dark_gray>");
                    break;
                case "9":
                    matcher.appendReplacement(buffer, "<blue>");
                    break;
                case "a":
                    matcher.appendReplacement(buffer, "<green>");
                    break;
                case "b":
                    matcher.appendReplacement(buffer, "<aqua>");
                    break;
                case "c":
                    matcher.appendReplacement(buffer, "<red>");
                    break;
                case "d":
                    matcher.appendReplacement(buffer, "<light_purple>");
                    break;
                case "e":
                    matcher.appendReplacement(buffer, "<yellow>");
                    break;
                case "f":
                    matcher.appendReplacement(buffer, "<white>");
                    break;
                case "k":
                    matcher.appendReplacement(buffer, "<obfuscated>");
                    break;
                case "l":
                    matcher.appendReplacement(buffer, "<bold>");
                    break;
                case "m":
                    matcher.appendReplacement(buffer, "<strikethrough>");
                    break;
                case "n":
                    matcher.appendReplacement(buffer, "<underline>");
                    break;
                case "o":
                    matcher.appendReplacement(buffer, "<italic>");
                    break;
                default:
                    break;
            }
        }
        return matcher.appendTail(buffer).toString();
    }

    public static List<String> deleteLine(int blockIndex, int lineToDelete, List<String> inputLore){
        String[] buffer = inputLore.get(blockIndex).split("\n");
        String[] toBuffer = new String[buffer.length-1];
        if(lineToDelete < 1 || lineToDelete > buffer.length){
            return inputLore;
        }

        for(int i = 0; i < buffer.length-1 ;i++){
            if(i >= lineToDelete-1){
                toBuffer[i] = buffer[i+1];
            } else{
                toBuffer[i] = buffer[i];
            }
        }

        inputLore.set(blockIndex, String.join("\n", toBuffer));

        return inputLore;
    }

    public static int countValidCharacters(String input){
        String buffer = input.replaceAll("&#" + "([A-Fa-f0-9]{6})", "$1");
        ChatColor.stripColor(buffer);
        int count = input.length();

        return count;
    }

    /**
     * The colour and formats text is in after this word, given the ones it was in before it,
     * as MiniMessage tags. A colour code (&c, &#rrggbb, or the section colour &- leaves)
     * replaces what came before; a format code (&l, &o...) adds to the colour it follows.
     */
    public static String styleAfter(String word, String styleBefore) {
        Matcher matcher = STYLE_CODE.matcher(word);
        String style = styleBefore;
        while (matcher.find()) {
            String code = matcher.group();
            String tag = translateColorCodes(translateHexColorCodes("&#", "", code));
            style = FORMAT_CODES.indexOf(code.charAt(1)) >= 0 ? style + tag : tag;
        }
        return style;
    }

    public static String revertColor(String string){
        final Pattern hexPattern = Pattern.compile(ChatColor.COLOR_CHAR + "x" + ChatColor.COLOR_CHAR + "([A-Fa-f0-9])" + ChatColor.COLOR_CHAR + "([A-Fa-f0-9])" + ChatColor.COLOR_CHAR + "([A-Fa-f0-9])" + ChatColor.COLOR_CHAR + "([A-Fa-f0-9])" + ChatColor.COLOR_CHAR + "([A-Fa-f0-9])" + ChatColor.COLOR_CHAR + "([A-Fa-f0-9])");

        Matcher hexMatcher = hexPattern.matcher(string);
        StringBuffer buffer = new StringBuffer();

        while (hexMatcher.find()) {
            String hexColor = hexMatcher.group(1) + hexMatcher.group(2) + hexMatcher.group(3) + hexMatcher.group(4) + hexMatcher.group(5) + hexMatcher.group(6);
            hexMatcher.appendReplacement(buffer, "&#" + hexColor);
        }
        hexMatcher.appendTail(buffer);

        String intermediateString = buffer.toString();

        return translateColorCodes(intermediateString.replace(ChatColor.COLOR_CHAR, '&'));


    }

    public static String stripColor(String input){
        return MINI_MESSAGE.stripTags(input);
    }

}
