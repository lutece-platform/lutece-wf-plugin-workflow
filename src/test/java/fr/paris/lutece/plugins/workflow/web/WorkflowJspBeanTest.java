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
package fr.paris.lutece.plugins.workflow.web;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.workflow.utils.WorkflowUtils;
import fr.paris.lutece.plugins.workflowcore.business.action.Action;
import fr.paris.lutece.plugins.workflowcore.business.icon.IIconDAO;
import fr.paris.lutece.plugins.workflowcore.business.icon.Icon;
import fr.paris.lutece.plugins.workflowcore.business.state.IStateDAO;
import fr.paris.lutece.plugins.workflowcore.business.state.State;
import fr.paris.lutece.plugins.workflowcore.business.workflow.IWorkflowDAO;
import fr.paris.lutece.plugins.workflowcore.business.workflow.Workflow;
import fr.paris.lutece.plugins.workflowcore.service.action.IActionService;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.portal.service.admin.AccessDeniedException;
import fr.paris.lutece.portal.service.message.AdminMessage;
import fr.paris.lutece.portal.service.message.AdminMessageService;
import fr.paris.lutece.portal.service.security.ISecurityTokenService;
import fr.paris.lutece.portal.service.security.SecurityTokenService;
import fr.paris.lutece.test.AdminUserUtils;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;
import jakarta.inject.Inject;

/**
 * WorkflowJspBean Test: change of the order of the states, actions and tasks
 */
public class WorkflowJspBeanTest extends LuteceTestCase
{
    private static final String JSP_DO_CHANGE_ORDER_STATE = "jsp/admin/plugins/workflow/DoChangeOrderState.jsp";
    private static final String JSP_DO_CHANGE_ORDER_ACTION = "jsp/admin/plugins/workflow/DoChangeOrderAction.jsp";
    private static final String JSP_DO_CHANGE_ORDER_TASK = "jsp/admin/plugins/workflow/DoChangeOrderTask.jsp";

    @Inject
    private WorkflowJspBean _bean;
    @Inject
    private ISecurityTokenService _securityTokenService;
    @Inject
    private IStateDAO _stateDAO;
    @Inject
    private IWorkflowDAO _workflowDAO;
    @Inject
    private IIconDAO _iconDAO;
    @Inject
    private IActionService _actionService;

    private Icon _icon;
    private Workflow _workflow;
    private Workflow _otherWorkflow;
    private State _state1;
    private State _state2;
    private State _otherState1;
    private State _otherState2;

    @BeforeEach
    protected void createWorkflows( )
    {
        _icon = new Icon( );
        _icon.setName( "icon" );
        _iconDAO.insert( _icon );

        _workflow = createWorkflow( "wf_order" );
        _otherWorkflow = createWorkflow( "wf_other" );
        _otherWorkflow.setWorkgroup( "junit_workgroup_without_user" );
        _workflowDAO.store( _otherWorkflow );
        _state1 = createState( _workflow, 1 );
        _state2 = createState( _workflow, 2 );
        _otherState1 = createState( _otherWorkflow, 1 );
        _otherState2 = createState( _otherWorkflow, 2 );
    }

    @AfterEach
    protected void removeWorkflows( )
    {
        for ( State state : new State [ ] { _state1, _state2, _otherState1, _otherState2 } )
        {
            _stateDAO.delete( state.getId( ) );
        }
        _workflowDAO.delete( _workflow.getId( ) );
        _workflowDAO.delete( _otherWorkflow.getId( ) );
        _iconDAO.delete( _icon.getId( ) );
    }

    private Workflow createWorkflow( String strName )
    {
        Workflow workflow = new Workflow( );
        workflow.setName( strName );
        workflow.setCreationDate( WorkflowUtils.getCurrentTimestamp( ) );
        workflow.setDescription( strName );
        workflow.setEnabled( true );
        workflow.setWorkgroup( "all" );
        _workflowDAO.insert( workflow );

        return workflow;
    }

    private State createState( Workflow workflow, int nOrder )
    {
        State state = new State( );
        state.setName( workflow.getName( ) + nOrder );
        state.setDescription( "description" );
        state.setIcon( _icon );
        state.setInitialState( false );
        state.setRequiredWorkgroupAssigned( false );
        state.setWorkflow( workflow );
        state.setOrder( nOrder );
        _stateDAO.insert( state );

        return state;
    }

    private MockHttpServletRequest getRequest( String strTokenAction )
    {
        MockHttpServletRequest request = new MockHttpServletRequest( );
        request.setMethod( "POST" );

        if ( strTokenAction != null )
        {
            request.setParameter( SecurityTokenService.PARAMETER_TOKEN, _securityTokenService.getToken( request, strTokenAction ) );
        }

        return request;
    }

    @Test
    public void testDoChangeOrderStateNoToken( )
    {
        MockHttpServletRequest request = getRequest( null );
        request.setParameter( "id_state", Integer.toString( _state2.getId( ) ) );
        request.setParameter( "order_id", "1" );

        assertThrows( AccessDeniedException.class, ( ) -> _bean.doChangeOrderState( request ) );
        assertEquals( 2, _stateDAO.load( _state2.getId( ) ).getOrder( ) );
    }

    @Test
    public void testDoChangeOrderStateUnknownState( ) throws AccessDeniedException
    {
        MockHttpServletRequest request = getRequest( JSP_DO_CHANGE_ORDER_STATE );
        request.setParameter( "id_state", "999999" );
        request.setParameter( "order_id", "1" );

        assertNotNull( _bean.doChangeOrderState( request ) );
    }

    @Test
    public void testDoChangeOrderStateIgnoresWorkflowOfRequest( ) throws AccessDeniedException
    {
        MockHttpServletRequest request = getRequest( JSP_DO_CHANGE_ORDER_STATE );
        request.setParameter( "id_state", Integer.toString( _state2.getId( ) ) );
        request.setParameter( "order_id", "1" );
        request.setParameter( "id_workflow", Integer.toString( _otherWorkflow.getId( ) ) );

        _bean.doChangeOrderState( request );

        assertEquals( 1, _stateDAO.load( _state2.getId( ) ).getOrder( ) );
        assertEquals( 2, _stateDAO.load( _state1.getId( ) ).getOrder( ) );
        // The workflow given in the request is not changed
        assertEquals( 1, _stateDAO.load( _otherState1.getId( ) ).getOrder( ) );
        assertEquals( 2, _stateDAO.load( _otherState2.getId( ) ).getOrder( ) );
    }

    @Test
    public void testDoChangeOrderActionNoTokenAndUnknownAction( ) throws AccessDeniedException
    {
        MockHttpServletRequest request = getRequest( null );
        request.setParameter( "id_action", "999999" );

        assertThrows( AccessDeniedException.class, ( ) -> _bean.doChangeOrderAction( request ) );

        MockHttpServletRequest requestWithToken = getRequest( JSP_DO_CHANGE_ORDER_ACTION );
        requestWithToken.setParameter( "id_action", "999999" );

        assertNotNull( _bean.doChangeOrderAction( requestWithToken ) );
    }

    @Test
    public void testDoChangeOrderTaskNoTokenAndUnknownTask( ) throws AccessDeniedException
    {
        MockHttpServletRequest request = getRequest( null );
        request.setParameter( "id_task", "999999" );

        assertThrows( AccessDeniedException.class, ( ) -> _bean.doChangeOrderTask( request ) );

        MockHttpServletRequest requestWithToken = getRequest( JSP_DO_CHANGE_ORDER_TASK );
        requestWithToken.setParameter( "id_task", "999999" );

        assertNotNull( _bean.doChangeOrderTask( requestWithToken ) );
    }

    @Test
    public void testDoUpdateTaskOrderNoToken( )
    {
        MockHttpServletRequest request = getRequest( null );
        request.setParameter( "id_action", "999999" );

        AccessDeniedException exception = assertThrows( AccessDeniedException.class, ( ) -> _bean.doUpdateTaskOrder( request ) );
        // Refused on the token, before the action is loaded
        assertFalse( exception.getMessage( ).startsWith( "Action not found" ) );
    }

    private MockHttpServletRequest getUserRequest( )
    {
        MockHttpServletRequest request = getRequest( null );
        AdminUserUtils.registerAdminUserWithRight( request, new AdminUser( ), WorkflowJspBean.RIGHT_MANAGE_WORKFLOW );

        return request;
    }

    @Test
    public void testInitWorkflowOfAnotherWorkgroup( )
    {
        MockHttpServletRequest request = getUserRequest( );
        request.setParameter( "id_workflow", Integer.toString( _otherWorkflow.getId( ) ) );

        assertThrows( AccessDeniedException.class, ( ) -> _bean.init( request, WorkflowJspBean.RIGHT_MANAGE_WORKFLOW ) );
    }

    /**
     * The initialisation of the order of the states requires the token (W02-1)
     */
    @Test
    public void testDoUpdateStateOrderNeedsTheToken( ) throws AccessDeniedException
    {
        MockHttpServletRequest requestWithoutToken = getRequest( null );
        requestWithoutToken.setParameter( "id_workflow", Integer.toString( _workflow.getId( ) ) );
        assertThrows( AccessDeniedException.class, ( ) -> _bean.doUpdateStateOrder( requestWithoutToken ) );
        assertEquals( 2, _stateDAO.load( _state2.getId( ) ).getOrder( ) );

        MockHttpServletRequest request = getRequest( "jsp/admin/plugins/workflow/DoUpdateStateOrder.jsp" );
        request.setParameter( "id_workflow", Integer.toString( _workflow.getId( ) ) );
        _bean.doUpdateStateOrder( request );
    }

    /**
     * The import of a workflow kept in session is refused without the token of its confirmation (W01-1)
     */
    @Test
    public void testDoImportWorkflowRefusedWithoutToken( ) throws ReflectiveOperationException
    {
        java.lang.reflect.Field field = WorkflowJspBean.class.getDeclaredField( "_importWorkflowFileData" );
        field.setAccessible( true );
        Object bean = ( (org.jboss.weld.proxy.WeldClientProxy) _bean ).getMetadata( ).getContextualInstance( );
        field.set( bean, "{}".getBytes( java.nio.charset.StandardCharsets.UTF_8 ) );

        String strUrl = _bean.doImportWorkflow( getRequest( null ) );

        assertTrue( strUrl.contains( AdminMessageService.getMessageRelativeUrl( ) ), strUrl );
        assertNull( field.get( bean ), "the file kept in session is forgotten" );
    }

    /**
     * The initialisation of the order of the actions requires the token, and keeps the states before of the actions (W02-1)
     */
    /**
     * Linked actions: the actions that can be linked are saved, the others are told by a message (before, they were dropped silently)
     */
    @Test
    public void testRefusedLinkedActionsAreTold( ) throws AccessDeniedException
    {
        Action action = createAction( _workflow, "linked a" );
        Action linkable = createAction( _workflow, "linked b" );
        Action otherWorkflow = createAction( _otherWorkflow, "linked c" );

        try
        {
            MockHttpServletRequest request = getRequest( "admin/plugins/workflow/modify_action.html" );
            request.setParameter( "id_action", Integer.toString( action.getId( ) ) );
            request.addParameter( "id_linked_action", Integer.toString( linkable.getId( ) ) );
            request.addParameter( "id_linked_action", Integer.toString( otherWorkflow.getId( ) ) );

            String strUrl = _bean.doModifyLinkedActions( request );

            assertTrue( strUrl.contains( "AdminMessage" ), strUrl );
            assertEquals( List.of( linkable.getId( ) ), new ArrayList<>( _actionService.getListIdsLinkedAction( action.getId( ) ) ) );

            MockHttpServletRequest requestOk = getRequest( "admin/plugins/workflow/modify_action.html" );
            requestOk.setParameter( "id_action", Integer.toString( action.getId( ) ) );
            requestOk.addParameter( "id_linked_action", Integer.toString( linkable.getId( ) ) );

            String strUrlOk = _bean.doModifyLinkedActions( requestOk );

            assertFalse( strUrlOk.contains( "AdminMessage" ), strUrlOk );
        }
        finally
        {
            for ( Action a : new Action [ ] { action, linkable, otherWorkflow } )
            {
                _actionService.remove( a.getId( ) );
            }
        }
    }

    private Action createAction( Workflow workflow, String strName )
    {
        Action action = new Action( );
        action.setName( strName );
        action.setDescription( "description" );
        action.setIcon( _icon );
        action.setListIdStateBefore( List.of( ( workflow == _workflow ? _state1 : _otherState1 ).getId( ) ) );
        action.setStateAfter( workflow == _workflow ? _state2 : _otherState2 );
        action.setWorkflow( workflow );
        action.setOrder( 1 );
        _actionService.create( action );
        return action;
    }

    @Test
    public void testDoUpdateActionOrderKeepsTheStatesBefore( ) throws AccessDeniedException
    {
        Action action = new Action( );
        action.setName( "action order" );
        action.setDescription( "description" );
        action.setIcon( _icon );
        action.setListIdStateBefore( List.of( _state1.getId( ) ) );
        action.setStateAfter( _state2 );
        action.setWorkflow( _workflow );
        action.setOrder( 5 );
        _actionService.create( action );

        try
        {
            MockHttpServletRequest requestWithoutToken = getRequest( null );
            requestWithoutToken.setParameter( "id_workflow", Integer.toString( _workflow.getId( ) ) );
            assertThrows( AccessDeniedException.class, ( ) -> _bean.doUpdateActionOrder( requestWithoutToken ) );

            MockHttpServletRequest request = getRequest( "jsp/admin/plugins/workflow/DoUpdateActionOrder.jsp" );
            request.setParameter( "id_workflow", Integer.toString( _workflow.getId( ) ) );
            _bean.doUpdateActionOrder( request );

            Action stored = _actionService.findByPrimaryKey( action.getId( ) );
            assertEquals( 1, stored.getOrder( ) );
            assertEquals( List.of( _state1.getId( ) ), stored.getListIdStateBefore( ) );
        }
        finally
        {
            _actionService.remove( action.getId( ) );
        }
    }

    /**
     * An id written with the digits of another script (read as a number by the views) is checked as well (W02-2)
     */
    @Test
    public void testInitStateOfAnotherWorkgroupInOtherDigits( )
    {
        MockHttpServletRequest request = getUserRequest( );
        StringBuilder sbArabicIndicDigits = new StringBuilder( );
        for ( char c : Integer.toString( _otherState1.getId( ) ).toCharArray( ) )
        {
            sbArabicIndicDigits.append( (char) ( '\u0660' + ( c - '0' ) ) );
        }
        request.setParameter( "id_state", sbArabicIndicDigits.toString( ) );

        assertThrows( AccessDeniedException.class, ( ) -> _bean.init( request, WorkflowJspBean.RIGHT_MANAGE_WORKFLOW ) );
    }

    @Test
    public void testInitStateOfAnotherWorkgroup( )
    {
        MockHttpServletRequest request = getUserRequest( );
        request.setParameter( "id_state", Integer.toString( _otherState1.getId( ) ) );

        assertThrows( AccessDeniedException.class, ( ) -> _bean.init( request, WorkflowJspBean.RIGHT_MANAGE_WORKFLOW ) );
    }

    @Test
    public void testInitWorkflowOfAllWorkgroups( ) throws AccessDeniedException
    {
        MockHttpServletRequest request = getUserRequest( );
        request.setParameter( "id_workflow", Integer.toString( _workflow.getId( ) ) );
        request.setParameter( "id_state", Integer.toString( _state1.getId( ) ) );

        _bean.init( request, WorkflowJspBean.RIGHT_MANAGE_WORKFLOW );
    }
    @Test
    public void testDoCreateActionWithoutStateBeforeReturnsToTheCreationScreen( ) throws AccessDeniedException
    {
        MockHttpServletRequest request = getUserRequest( );
        request.setParameter( "id_workflow", Integer.toString( _workflow.getId( ) ) );
        _bean.init( request, WorkflowJspBean.RIGHT_MANAGE_WORKFLOW );
        request.setParameter( "name", "action without state before" );
        request.setParameter( "description", "description" );
        request.setParameter( "id_state_after", Integer.toString( _state2.getId( ) ) );

        String strUrl = _bean.doCreateAction( request );

        assertTrue( strUrl.endsWith( AdminMessageService.getMessageRelativeUrl( ) ), strUrl );
        AdminMessage message = AdminMessageService.getMessage( request );
        assertTrue( message.getBackUrl( ).endsWith( "jsp/admin/plugins/workflow/CreateAction.jsp?id_workflow=" + _workflow.getId( ) ),
                message.getBackUrl( ) );
    }

    @Test
    public void testDoCreateStateWithoutNameReturnsToTheCreationScreen( ) throws AccessDeniedException
    {
        MockHttpServletRequest request = getUserRequest( );
        request.setParameter( "id_workflow", Integer.toString( _workflow.getId( ) ) );
        _bean.init( request, WorkflowJspBean.RIGHT_MANAGE_WORKFLOW );
        request.setParameter( SecurityTokenService.PARAMETER_TOKEN,
                _securityTokenService.getToken( request, "admin/plugins/workflow/create_state.html" ) );

        String strUrl = _bean.doCreateState( request );

        assertTrue( strUrl.endsWith( AdminMessageService.getMessageRelativeUrl( ) ), strUrl );
        assertTrue( AdminMessageService.getMessage( request ).getBackUrl( )
                .endsWith( "jsp/admin/plugins/workflow/CreateState.jsp?id_workflow=" + _workflow.getId( ) ) );
    }

    @Test
    public void testRemoveStateUsedAsAlternativeStateIsRefused( ) throws AccessDeniedException
    {
        Action action = new Action( );
        action.setName( "action with alternative state" );
        action.setDescription( "description" );
        action.setIcon( _icon );
        action.setWorkflow( _workflow );
        action.setListIdStateBefore( List.of( _state1.getId( ) ) );
        action.setStateAfter( _state1 );
        action.setAlternativeStateAfter( _state2 );
        action.setOrder( 1 );
        _actionService.create( action );

        try
        {
            MockHttpServletRequest request = getUserRequest( );
            request.setParameter( "id_state", Integer.toString( _state2.getId( ) ) );
            _bean.init( request, WorkflowJspBean.RIGHT_MANAGE_WORKFLOW );

            String strUrl = _bean.getConfirmRemoveState( request );

            assertTrue( strUrl.endsWith( AdminMessageService.getMessageRelativeUrl( ) ), strUrl );
            AdminMessage message = AdminMessageService.getMessage( request );
            assertEquals( AdminMessage.TYPE_STOP, message.getType( ) );
            assertEquals( "Actions of the workflow are associated with this state, you cannot delete this state!", message.getText( Locale.ENGLISH ) );
        }
        finally
        {
            _actionService.remove( action.getId( ) );
        }
    }

    @Test
    public void testDoCopyStateOfAnUnknownStateReturnsToTheList( ) throws Exception
    {
        MockHttpServletRequest request = getUserRequest( );
        request.setParameter( "id_state", "999999" );
        _bean.init( request, WorkflowJspBean.RIGHT_MANAGE_WORKFLOW );
        request.setParameter( SecurityTokenService.PARAMETER_TOKEN, _securityTokenService.getToken( request, "jsp/admin/plugins/workflow/DoCopyState.jsp" ) );

        String strUrl = _bean.doCopyState( request );

        assertTrue( strUrl.endsWith( "jsp/admin/plugins/workflow/ManageWorkflow.jsp" ), strUrl );
    }

    @Test
    public void testGetModifyReflexiveActionOfAnUnknownStateShowsTheList( ) throws AccessDeniedException
    {
        MockHttpServletRequest request = getUserRequest( );
        request.setParameter( "id_state", "999999" );
        _bean.init( request, WorkflowJspBean.RIGHT_MANAGE_WORKFLOW );

        assertNotNull( _bean.getModifyReflexiveAction( request ) );
    }

    @Test
    public void testDoAddTaskToReflexiveActionOfAnUnknownStateReturnsToTheList( ) throws AccessDeniedException
    {
        MockHttpServletRequest request = getUserRequest( );
        request.setParameter( "id_state", "999999" );
        _bean.init( request, WorkflowJspBean.RIGHT_MANAGE_WORKFLOW );
        request.setParameter( SecurityTokenService.PARAMETER_TOKEN,
                _securityTokenService.getToken( request, "admin/plugins/workflow/modify_reflexive_action.html" ) );

        String strUrl = _bean.doAddTaskToReflexiveAction( request );

        assertTrue( strUrl.endsWith( "jsp/admin/plugins/workflow/ManageWorkflow.jsp" ), strUrl );
    }

    @Test
    public void testGetConfirmImportWorkflowWithoutFileShowsAnError( ) throws AccessDeniedException
    {
        MockHttpServletRequest request = getUserRequest( );
        _bean.init( request, WorkflowJspBean.RIGHT_MANAGE_WORKFLOW );
        // a request that passes the token check but is not a file upload
        request.setParameter( SecurityTokenService.PARAMETER_TOKEN,
                _securityTokenService.getToken( request, "jsp/admin/plugins/workflow/ConfirmImportWorkflow.jsp" ) );

        String strUrl = _bean.getConfirmImportWorkflow( request );

        assertTrue( strUrl.endsWith( AdminMessageService.getMessageRelativeUrl( ) ), strUrl );
        assertEquals( AdminMessage.TYPE_ERROR, AdminMessageService.getMessage( request ).getType( ) );
    }

    @Test
    public void testGetConfirmRemoveTaskOfAnUnknownTaskReturnsToTheList( ) throws AccessDeniedException
    {
        MockHttpServletRequest request = getUserRequest( );
        request.setParameter( "id_task", "999999" );
        _bean.init( request, WorkflowJspBean.RIGHT_MANAGE_WORKFLOW );

        String strUrl = _bean.getConfirmRemoveTask( request );

        assertTrue( strUrl.endsWith( "jsp/admin/plugins/workflow/ManageWorkflow.jsp" ), strUrl );
    }

    @Test
    public void testDoCopyTaskOfAnUnknownTaskReturnsToTheList( ) throws Exception
    {
        MockHttpServletRequest request = getUserRequest( );
        request.setParameter( "id_task", "999999" );
        _bean.init( request, WorkflowJspBean.RIGHT_MANAGE_WORKFLOW );
        request.setParameter( SecurityTokenService.PARAMETER_TOKEN, _securityTokenService.getToken( request, "jsp/admin/plugins/workflow/DoCopyTask.jsp" ) );

        String strUrl = _bean.doCopyTask( request );

        assertTrue( strUrl.endsWith( "jsp/admin/plugins/workflow/ManageWorkflow.jsp" ), strUrl );
    }
}
