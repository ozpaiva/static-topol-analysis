package anon.commons.packdepgraph;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import anon.commons.callgraph.Method;
import anon.commons.digraph.Digraph;
import anon.commons.digraph.Node;

public class Package extends Node {
	
	private String signature;
	
	private String classloader;
	
	private Set<Method> methods;
	
	public Package(Digraph<Package, Dependency> d, int id, String signature, 
			String classloader) {
		super(d, id);
		
		this.signature = signature;
		this.classloader = classloader;
		this.methods = new HashSet<Method>();
	}

	public String getSignature() {
		return signature;
	}
	
	public String getClassloader() {
		return classloader;
	}
	
	public void addMethod(Method m) {
		assert m != null;
		
		methods.add(m);
	}
	
	public boolean hasMethod(Method m) {
		return methods.contains(m);
	}
	
	public List<Method> getMethods() {
		List<Method> result = new ArrayList<Method>();
		
		for (Method m : methods)
			result.add(m);
		
		return result;
	}
	
	@Override
	public String toString() {
		return "Package [signature=" + signature + ", classloader=" + classloader + 
				", methods=" + methods + ", id=" + id + "]";
	}

	@Override
	public int hashCode() {
		return Objects.hash(classloader, signature);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		Package other = (Package) obj;
		return Objects.equals(classloader, other.classloader) && Objects.equals(signature, other.signature);
	}
		
}
