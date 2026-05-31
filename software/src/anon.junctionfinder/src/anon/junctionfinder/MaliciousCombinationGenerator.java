package anon.junctionfinder;

public abstract class MaliciousCombinationGenerator {
	
	public static final String[] INTERPRETER_METHODS = new String[]{
			"java.lang.Runtime.exec(", "java.lang.ProcessBuilder.<init>(", 
			"java.lang.ProcessBuilder.command(", "java.lang.ProcessBuilder.start(", 
			"java.awt.Desktop.open(", "javax.script.ScriptEngine.eval(", 
			"javax.script.AbstractScriptEngine.eval("
			};
	
	public static final String[] NETWORK_CONN_METHODS = new String[] {
			"java.net.Socket.<init>(", "java.net.URLConnection.connect(",
			"java.net.URL.openStream(", "java.net.URL.openConnection("
	};
	
	public static final String[] NETWORK_READ_METHODS = new String[] {
			"java.net.Socket.getInputStream(",
			"java.net.URLConnection.getInputStream(",
			"java.net.URL.openStream("
	};
	
	public static final String[] NETWORK_WRITE_METHODS = new String[] {
			"java.net.Socket.getOutputStream(",
			"java.net.URLConnection.getOutputStream("
	};	
	
	public static final String[] INTROSPECTION_METHODS = new String[] {
		"java.lang.Class.newInstance(",
		"java.lang.reflect.Method.invoke("
	};

	public static final String[] INTROSPECTION_METHODS_GAMBS = new String[] {
			"java.lang.Class.newInstance(",
			"java.lang.reflect.Method.invoke(",
			"java.lang.System.load(",
			"java.lang.System.loadLibrary("
		};
	
	public static final String[] FILE_WRITE_METHODS = new String[] {
			"java.io.FileOutputStream.write(",
			"java.io.FileOutputStream.<init>(",
			"java.nio.file.Files.newBufferedWriter(",
			"java.nio.file.Files.write(",
			"java.io.FileWriter.write(",
			"java.io.FileWriter.<init>(",
			"java.io.RandomAccessFile.write"
	};
	
	public static final String[] FILE_READ_METHODS = new String[] {
			"java.io.FileInputStream.read(",
			"java.io.FileInputStream.<init>(",
			"java.nio.file.Files.newInputStream(",
			"java.nio.file.Files.newBufferedReader(",
			"java.nio.file.Files.readAllBytes(",
			"java.nio.file.Files.readAllLines(",
			"java.io.FileReader.read(",
			"java.io.FileReader.<init>(",
			"java.io.RandomAccessFile.read",
	};
	
	public static final String[] NETWORK_CLASSLOADER_METHODS = new String[] {
			"java.net.URLClassLoader.<init>(",
			"java.net.URLClassLoader.newInstance​(",
	};
	
	public static final String[] ENVIRONMENT_READ_METHODS = new String[] {
			"java.lang.System.getProperty(",
			"java.lang.System.getProperties(",
			"java.lang.System.getenv("
	};
	
	public static MaliciousCombinationGenerator[] getAllGenerators() {
		return new MaliciousCombinationGenerator[] {
				new ReverseShellGenerator(),
				new DropperGenerator(),
				new ExfiltratorGenerator()
		};
	}
	
	public abstract void reset();
	public abstract boolean hasNext();
	public abstract String[] next();
	public abstract String getDescriptor(); 
	
	public static final class ReverseShellGenerator extends MaliciousCombinationGenerator {
		
		private int i, j;
		
		public ReverseShellGenerator() {
			reset();
		}
		
		public void reset() {
			i = j = 0;
		}
		
		public boolean hasNext() {
			return i < INTERPRETER_METHODS.length && j < NETWORK_READ_METHODS.length;
		}
		
		public String[] next() {
			if (!hasNext())
				throw new IllegalStateException("There is no next");
			
			String[] result = new String[2];
			
			result[0] = INTERPRETER_METHODS[i];
			result[1] = NETWORK_READ_METHODS[j];
			
			j++;
			if (j == NETWORK_READ_METHODS.length) {
				i++;
				if (i < INTERPRETER_METHODS.length) {
					j=0;
				}
			}
			
			return result;
		}

		@Override
		public String getDescriptor() {
			return "Reverse Shell Combinations";
		}
	}
	
	public static final class DropperGenerator extends MaliciousCombinationGenerator {
		
		private int i, j, k, l;
		
		public DropperGenerator() {
			reset();
		}
		
		@Override
		public void reset() {
			i = j = k = l = 0;
		}

		@Override
		public boolean hasNext() {
			return i==0 || (
					k < NETWORK_CLASSLOADER_METHODS.length 
					&&
					j < INTROSPECTION_METHODS.length
					);
		}

		@Override
		public String[] next() {
			if (!hasNext())
				throw new IllegalStateException("There is no next");
			
			String[] result;
			
			if (i == 0) {
				result = new String[3];
				
				result[0] = INTROSPECTION_METHODS_GAMBS[j];
				result[1] = NETWORK_READ_METHODS[k];
				result[2] = FILE_WRITE_METHODS[l];
				
				l++;
				if (l == FILE_WRITE_METHODS.length) {
					k++;
					if (k == NETWORK_READ_METHODS.length) {
						j++;
						if (j == INTROSPECTION_METHODS_GAMBS.length) {
							i=1;
							j=k=l=0;
						} else {
							k=l=0;
						}
					} else {
						l=0;
					}
				}
				
			} else {
				result = new String[2];
				
				result[0] = INTROSPECTION_METHODS[j];
				result[1] = NETWORK_CLASSLOADER_METHODS[k];
				
				k++;
				if (k == NETWORK_CLASSLOADER_METHODS.length) {
					j++;
					if (j < INTROSPECTION_METHODS.length) {
						k=0;
					}
				}
			}
			
			return result;
		}

		@Override
		public String getDescriptor() {
			return "Dropper Combinations";
		}
		
	}
	
	public static final class ExfiltratorGenerator extends MaliciousCombinationGenerator {
		private int i, j, k;
		
		public ExfiltratorGenerator() {
			reset();
		}
		
		public void reset() {
			i = j = k = 0;
		}
		
		public boolean hasNext() {
			return i==0 || (
					j < FILE_READ_METHODS.length 
					&& 
					k < NETWORK_WRITE_METHODS.length
					);
		}
		
		public String[] next() {
			if (!hasNext())
				throw new IllegalStateException("There is no next");
			
			String[] result = new String[2];
			
			if (i == 0) {
				result[0] = ENVIRONMENT_READ_METHODS[j];
				result[1] = NETWORK_WRITE_METHODS[k];
				
				k++;
				if (k == NETWORK_WRITE_METHODS.length) {
					j++;
					if (j == ENVIRONMENT_READ_METHODS.length) {
						i=1;
						j=k=0;
					} else {
						k=0;
					}
				}
			} else {
				result[0] = FILE_READ_METHODS[j];
				result[1] = NETWORK_WRITE_METHODS[k];

				k++;
				if (k == NETWORK_WRITE_METHODS.length) {
					j++;
					if (j < FILE_READ_METHODS.length) {
						k=0;
					}
				}				
			}
			
			return result;
		}
		
		@Override
		public String getDescriptor() {
			return "Exfiltrator Combinations";
		}
	}
}
