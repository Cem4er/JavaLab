package StorageUtil.Errors;

public class CsvParseException extends Exception {

    private final CsvErrorsCode errorCode;
    private final int lineNumber;

    public CsvParseException(CsvErrorsCode errorsCode, int lineNumber, String message){
        super(message);
        this.errorCode = errorsCode;
        this.lineNumber = lineNumber;
    }

    public CsvErrorsCode getErrorCode(){
        return errorCode;
    }

    public int getLineNumber(){
        return lineNumber;
    }
}
