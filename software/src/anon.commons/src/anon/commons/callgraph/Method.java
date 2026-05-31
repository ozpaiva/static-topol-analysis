package anon.commons.callgraph;

import anon.commons.digraph.Digraph;
import anon.commons.digraph.Node;

/**
 * 
 */
public class Method extends Node {
	
	/**
	 * 
	 */
	protected String context;
	
	/**
	 * 
	 */
	protected String classLoader;
	
	/**
	 * 
	 */
	protected String packageName;
	
	/**
	 * 
	 */
	protected String signature;	
	
	/**
	 * 
	 * @param d
	 * @param id
	 * @param context
	 * @param classLoader
	 * @param packageName
	 * @param signature
	 */
	public Method(
			Digraph<?, ?> d, int id, String context, String classLoader, 
			String packageName, String signature) 
	{
		super(d, id);
		this.context = context;
		this.classLoader = classLoader;
		this.packageName = packageName;
		this.signature = signature;
	}
	
	public Method getTransposedCopy(Digraph<?, ?> d) {
		return new Method(
				d, this.id, this.context, this.classLoader, 
				this.packageName, this.signature);
	}
	
	public String getContext() {
		return context;
	}

	public String getClassLoader() {
		return classLoader;
	}

	public String getPackageName() {
		return packageName;
	}

	public String getSignature() {
		return signature;
	}

	@Override
	public String toString() {
		return "Method [id=" + id + ", context=" + context + ", classLoader=" + 
	            classLoader + ", packageName=" + packageName + 
	            ", signature=" + signature + "]";
	}
	
}
