/*
 * Copyright (c) 2002-2022, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.workflow.modules.archive.daemon;

import fr.paris.lutece.plugins.workflow.modules.archive.ArchivalType;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;

import org.apache.commons.collections.CollectionUtils;

import fr.paris.lutece.plugins.workflow.modules.archive.business.ArchiveConfig;
import fr.paris.lutece.plugins.workflow.modules.archive.service.ArchiveService;
import fr.paris.lutece.plugins.workflow.modules.archive.service.IArchiveService;
import fr.paris.lutece.plugins.workflowcore.business.action.Action;
import fr.paris.lutece.plugins.workflowcore.business.action.ActionFilter;
import fr.paris.lutece.plugins.workflowcore.business.resource.ResourceWorkflow;
import fr.paris.lutece.plugins.workflowcore.business.resource.ResourceWorkflowFilter;
import fr.paris.lutece.plugins.workflowcore.business.task.ITaskType;
import fr.paris.lutece.plugins.workflowcore.business.workflow.Workflow;
import fr.paris.lutece.plugins.workflowcore.business.workflow.WorkflowFilter;
import fr.paris.lutece.plugins.workflowcore.service.action.ActionService;
import fr.paris.lutece.plugins.workflowcore.service.action.IActionService;
import fr.paris.lutece.plugins.workflowcore.service.resource.IResourceWorkflowService;
import fr.paris.lutece.plugins.workflowcore.service.resource.ResourceWorkflowService;
import fr.paris.lutece.plugins.workflowcore.service.task.ITask;
import fr.paris.lutece.plugins.workflowcore.service.task.ITaskService;
import fr.paris.lutece.plugins.workflowcore.service.task.TaskService;
import fr.paris.lutece.plugins.workflowcore.service.workflow.IWorkflowService;
import fr.paris.lutece.plugins.workflowcore.service.workflow.WorkflowService;
import fr.paris.lutece.portal.service.daemon.Daemon;
import fr.paris.lutece.portal.service.util.RepeatedErrorLog;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import jakarta.enterprise.inject.literal.NamedLiteral;
import jakarta.enterprise.inject.spi.CDI;

public class ArchiveDaemon extends Daemon
{
    private static final Logger LOGGER = LogManager.getLogger( );
    private static final RepeatedErrorLog CONFIG_ERRORS = new RepeatedErrorLog( LOGGER );
    private static final RepeatedErrorLog ARCHIVE_ERRORS = new RepeatedErrorLog( LOGGER );
    private static final int MAX_IDS_BY_LINE = 100;
    private IWorkflowService _workflowService = CDI.current( ).select( IWorkflowService.class, NamedLiteral.of( WorkflowService.BEAN_SERVICE ) ).get( );
    private IActionService _actionService = CDI.current( ).select( IActionService.class, NamedLiteral.of( ActionService.BEAN_SERVICE ) ).get( );
    private ITaskService _taskService = CDI.current( ).select( ITaskService.class, NamedLiteral.of( TaskService.BEAN_SERVICE ) ).get( );
    private IResourceWorkflowService _resourceWorkflowService = CDI.current( ).select( IResourceWorkflowService.class, NamedLiteral.of( ResourceWorkflowService.BEAN_SERVICE ) ).get( );
    private IArchiveService _archiveService = CDI.current( ).select( IArchiveService.class, NamedLiteral.of( ArchiveService.BEAN_SERVICE ) ).get( );

    @Override
    public void run( )
    {
        WorkflowFilter workflowFilter = new WorkflowFilter( );
        workflowFilter.setIsEnabled( WorkflowFilter.FILTER_TRUE );

        List<Workflow> listWorkflows = _workflowService.getListWorkflowsByFilter( workflowFilter );

        for ( Workflow wf : listWorkflows )
        {
            ActionFilter filter = new ActionFilter( );
            filter.setAutomaticReflexiveAction( true );
            filter.setIdWorkflow( wf.getId( ) );

            List<Action> listAutomaticActions = _actionService.getListActionByFilter( filter );

            for ( Action action : listAutomaticActions )
            {
                processAction( action, wf );
            }
        }
    }

    private void processAction( Action action, Workflow wf )
    {
        List<ITask> listTasks = getListTaskByIdActionAndTaskType( action.getId( ), "taskTypeArchive", Locale.getDefault( ) );

        if ( CollectionUtils.isNotEmpty( listTasks ) )
        {
            ResourceWorkflowFilter filt = new ResourceWorkflowFilter( );
            filt.setListIdStateBefore( action.getListIdStateBefore( ) );
            filt.setIdWorkflow( wf.getId( ) );

            List<ResourceWorkflow> listResource = _resourceWorkflowService.getListResourceWorkflowByFilter( filt );
            if ( CollectionUtils.isNotEmpty( listResource ) )
            {
                for ( ITask task : listTasks )
                {
                    ArchiveConfig config = _archiveService.loadConfig( task );
                    if ( config == null )
                    {
                        CONFIG_ERRORS.errorWithoutException( "task." + task.getId( ), "The archive task " + task.getId( ) + " has no configuration: nothing is archived", new IllegalStateException( ) );
                        continue;
                    }
                    CONFIG_ERRORS.end( "task." + task.getId( ) );
                    archiveResources( listResource, task, config );
                }
            }
        }
    }

    /**
     * Archives the resources of a task, one by one: a failure does not stop the others.
     *
     * @param listResource
     *            the resources in the state of the action
     * @param task
     *            the archive task
     * @param config
     *            its configuration
     */
    void archiveResources( List<ResourceWorkflow> listResource, ITask task, ArchiveConfig config )
    {
        String strKey = "task." + task.getId( );
        List<Integer> listArchived = new ArrayList<>( );
        List<Integer> listFailed = new ArrayList<>( );

        for ( ResourceWorkflow resourceWorkflow : listResource )
        {
            try
            {
                if ( !_archiveService.isResourceUpForArchival( resourceWorkflow, config ) )
                {
                    continue;
                }
                if ( !_archiveService.canArchive( resourceWorkflow, config ) )
                {
                    // nothing is changed: the resource is taken again at the next run, the archiver wrote the reason
                    countFailed( );
                    LOGGER.debug( "The archive task {} does not archive the resource {} now", task.getId( ), resourceWorkflow.getIdResource( ) );
                    continue;
                }
                _archiveService.archiveResource( resourceWorkflow, task, config );
                listArchived.add( resourceWorkflow.getIdResource( ) );
            }
            catch( Exception e )
            {
                countFailed( );
                listFailed.add( resourceWorkflow.getIdResource( ) );
                ARCHIVE_ERRORS.error( strKey, "The archive task " + task.getId( ) + " cannot archive the resource " + resourceWorkflow.getIdResource( ),
                        RepeatedErrorLog.withoutMessages( e ) );
            }
        }

        countHandled( "resource(s) archived", listArchived.size( ) );
        if ( config.getTypeArchival( ) == ArchivalType.DELETE )
        {
            // the only trace of the deleted resources
            forEachPart( listArchived, part -> LOGGER.info( "The archive task {} deleted the resources {}", task.getId( ), part ) );
        }
        // the state of a resource is changed before it is archived: the daemon may not find it again
        forEachPart( listFailed, part -> LOGGER.error(
                "The archive task {} failed for the resources {}: those that are no longer in the state of the action are not tried again, archive them by hand",
                task.getId( ), part ) );
        if ( listFailed.isEmpty( ) )
        {
            ARCHIVE_ERRORS.end( strKey );
        }
    }

    private static void forEachPart( List<Integer> listIds, Consumer<List<Integer>> consumer )
    {
        for ( int i = 0; i < listIds.size( ); i += MAX_IDS_BY_LINE )
        {
            consumer.accept( listIds.subList( i, Math.min( i + MAX_IDS_BY_LINE, listIds.size( ) ) ) );
        }
    }

    private List<ITask> getListTaskByIdActionAndTaskType( int nIdAction, String taskType, Locale locale )
    {
        List<ITask> result = new ArrayList<>( );
        List<ITask> allTasks = _taskService.getListTaskByIdAction( nIdAction, locale );
        for ( ITask task : allTasks )
        {
            String currentType = Optional.ofNullable( task ).map( ITask::getTaskType ).map( ITaskType::getKey ).orElse( null );
            if ( taskType.equals( currentType ) )
            {
                result.add( task );
            }
        }
        return result;
    }
}
