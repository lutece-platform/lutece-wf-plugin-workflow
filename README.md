![](https://dev.lutece.paris.fr/jenkins/buildStatus/icon?job=wf-plugin-workflow-deploy)
[![Alerte](https://dev.lutece.paris.fr/sonar/api/project_badges/measure?project=fr.paris.lutece.plugins%3Aplugin-workflow&metric=alert_status)](https://dev.lutece.paris.fr/sonar/dashboard?id=fr.paris.lutece.plugins%3Aplugin-workflow)
[![Line of code](https://dev.lutece.paris.fr/sonar/api/project_badges/measure?project=fr.paris.lutece.plugins%3Aplugin-workflow&metric=ncloc)](https://dev.lutece.paris.fr/sonar/dashboard?id=fr.paris.lutece.plugins%3Aplugin-workflow)
[![Coverage](https://dev.lutece.paris.fr/sonar/api/project_badges/measure?project=fr.paris.lutece.plugins%3Aplugin-workflow&metric=coverage)](https://dev.lutece.paris.fr/sonar/dashboard?id=fr.paris.lutece.plugins%3Aplugin-workflow)

# Plugin Workflow

## Introduction

The Workflow plugin provides a complete workflow engine. It manages the lifecycle of resources by defining states, transitions, andassociated actions.

The workflow engine offers the following main features:

 
* Definition of workflows with configurable states and transitions
* Management of manual and automatic actions on resources
* Extensible task system (notification, comments, assignment, etc.)
* Complete history tracking of actions and state changes
* Access rights management by state and action (RBAC)
* Workgroup assignment and access constraints
* Automatic action execution via daemon
* REST API for external integration

## Configuration

 **Configuration Properties** 

The plugin properties file (workflow.properties) allows configuration of the following parameters:

 
*  `daemon.automaticActionDaemon.interval` : Execution interval for the automatic action processing daemon (in seconds)
*  `daemon.automaticActionDaemon.onstartup` : Enables (1) or disables (0) daemon execution at startup
*  `daemon.archiveDaemon.interval` : : Execution interval for the archive daemon (in seconds)
*  `daemon.archiveDaemon.onstartup` : : Enables (1) or disables (0) daemon execution at startup
*  `workflow.itemsPerPage` : default paginator value

 **Daemons to Activate** 

The plugin provides the following daemons that must be activated in the administration interface:

 
*  `AutomaticActionDaemon` : Daemon that processes pending automatic actions. It traverses eligible resources and executes automatic actions configured in workflows.

 **Caches** 

The plugin uses several caches to optimize performance:

 
* Workflow cache (WorkflowCache)
* State cache (StateCache)
* Action cache (ActionCache)

These caches are automatically managed and can be activated or cleared through the administration interface if necessary.

 **Logs** 

Each class has its own logger, whose name is the full name of the class: the messages of the plugin are on `fr.paris.lutece.plugins.workflow` and below (they were written on `lutece.application`). The level is the one of `fr.paris.lutece` in the `log4j2.xml` of the core (`info`, which is also the default level of Open Liberty). To get the `debug` messages of this plugin and of its modules only, set the level of `fr.paris.lutece.plugins.workflow` in `log4j2.xml`, or on a site with Open Liberty that declares it, the environment variable `LUTECE_TRACE_EXTRA=fr.paris.lutece.plugins.workflow.*=fine` (with the star). The name of a class gives its messages only. A filter or an alert on `lutece.application` must be completed with this name.

The access log of the core (`lutece.accessLogger.BO`) keeps who created, copied, imported, modified, enabled, disabled or removed a workflow: the id of the workflow only.

## Usage

 **Administration Rights** 

The following right should be granted to access to the workflow management feature :

 
*  `WORKFLOW_MANAGEMENT` : Workflow management

 **Administration RBAC (for roles)** 

The following RBAC rights are available, and should be associated to custom roles to manage each workflow separately :

 
*  `WORKFLOW_STATE_TYPE` : State management
*  `WORKFLOW_ACTION_TYPE` : Action management

 **Roles** 

Roles are defined in the CORE_ADMIN_ROLE and CORE_ADMIN_ROLE_RESOURCE tables to control access to various workflow features.

 **Workgroups** 

Workflow can be assigned to workgroups.

 **Java Services** 

Main services exposed by the plugin:

 
*  **WorkflowService** 
 
*  `getState(int idResource, String resourceType, int idWorkflow, Integer externalParentId)` : Retrieves the current state of a resource (or init the resource in the initial state on first call)
*  `doProcessAction(int idResource, String resourceType, int idAction, Integer externalParentId, HttpServletRequest request, Locale locale, boolean isAutomatic)` : Executes an action on a resource
*  `getActions(int idResource, String resourceType, int idWorkflow, AdminUser user)` : Retrieves available actions for a resource
*  `getDisplayDocumentHistory(int idResource, String resourceType, int idWorkflow, HttpServletRequest request, Locale locale)` : Displays action history
*  `getResourceIdListByIdState(int idState, String resourceType)` : Retrieves the list of resources in a given state
* ...

*  **StateService** 
 
*  `findByResource(int idResource, String resourceType, int idWorkflow)` : Retrieves the state of a resource
*  `getStatesListByIdWorkflow(int idWorkflow)` : Lists workflow states
* ...

*  **ActionService** 
 
*  `getListActionByIdStateBefore(int idStateBefore, int idWorkflow)` : Lists actions available from a state

*  **TaskService** 
 
*  `getListTaskByIdAction(int idAction, Locale locale)` : Lists tasks for an action

*  **ResourceHistoryService** 
 
*  `getAllHistoryByResource(int idResource, String resourceType, int idWorkflow)` : Retrieves complete resource history
*  `getLastHistoryResource(int idResource, String resourceType, int idWorkflow)` : Retrieves the last history entry


 **Workflow Tasks** 

The plugin provides several types of extensible tasks that can be associated with actions:

 
*  `TaskAssignment` : Assigning resources to users or workgroups
*  `TaskComment` : Adding comments to resources
*  `TaskNotification` : Sending email notifications
*  `taskArchive` Archive the resource
*  `taskConfirmAction` Confirmation step
*  `taskChoice` : Choice of next state

Each task can be configured through the administration interface and has its own set of parameters. It is possible to create new custom tasks by extending theabstract Task class from the library-workflow-core library.

 **Integration in a Plugin** 

To integrate the workflow into a custom plugin, simply use the WorkflowService by providing:

 
* A unique resource identifier (idResource)
* A resource type as a string (resourceType)
* The workflow identifier to use (idWorkflow)

Integration example:

```

import fr.paris.lutece.portal.service.workflow.WorkflowService;

// Initialize resource state
WorkflowService.getInstance().getState(idResource, "MY_RESOURCE_TYPE", idWorkflow, -1);

// Get available actions
Collection<Action> actions = WorkflowService.getInstance()
    .getActions(idResource, "MY_RESOURCE_TYPE", idWorkflow, adminUser);

// Execute an action
WorkflowService.getInstance().doProcessAction(idResource, "MY_RESOURCE_TYPE", 
    idAction, -1, request, locale, false);

```


## Upgrade to 7.1.0

An agent is offered, and may execute, the workflow actions of a resource only when the agent holds the permission `VIEW` on the current state of the resource (`WORKFLOW_STATE_TYPE`) and, when this state requires an assigned workgroup, belongs to one of the workgroups of the resource or holds `VIEW_ALL_WORKGROUP` on the state. Before 7.1.0 these checks applied to the display of the resources only.

No upgrade script grants this permission. Before deploying, give the permission `VIEW` on the states their actions start from (or on all the states) to the roles whose agents process workflow actions, otherwise these agents no longer see their actions. The users of the site (front office) and the automatic actions are not concerned.

This read-only query lists the roles that hold a permission on actions and no permission to view a state; a role that can view some states only also loses its actions on the other states:

```

SELECT DISTINCT ra.role_key
FROM core_admin_role_resource ra
WHERE ra.resource_type = 'WORKFLOW_ACTION_TYPE'
AND NOT EXISTS ( SELECT 1 FROM core_admin_role_resource rs
    WHERE rs.role_key = ra.role_key AND rs.resource_type = 'WORKFLOW_STATE_TYPE' AND rs.permission IN ( 'VIEW', '*' ) );

```

## Tasks that do nothing

These cases do not stop the action. A WARN gives the id of the task:

* `TaskAssignment`, when no workgroup is given (automatic action, or none chosen): the workgroups of the resource are kept.
* `TaskNotification`, when the task is not configured or when its mailing list has no recipient: nobody is notified.

A task of a module must accept a null request: an automatic action has no request and no current user.


[Maven documentation and reports](https://dev.lutece.paris.fr/plugins/plugin-workflow/)



 *generated by [xdoc2md](https://github.com/lutece-platform/tools-maven-xdoc2md-plugin) - do not edit directly.*